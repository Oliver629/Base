package com.base.boot.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.base.boot.dto.PrivateMessageSendRequest;
import com.base.boot.entity.Item;
import com.base.boot.entity.PrivateMessage;
import com.base.boot.entity.User;
import com.base.boot.exception.BusinessException;
import com.base.boot.mapper.ItemMapper;
import com.base.boot.mapper.PrivateMessageMapper;
import com.base.boot.mapper.UserMapper;
import com.base.boot.service.PrivateMessageService;
import com.base.boot.vo.ConversationVO;
import com.base.boot.vo.PrivateChatVO;
import com.base.boot.vo.PrivateMessageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PrivateMessageServiceImpl extends ServiceImpl<PrivateMessageMapper, PrivateMessage> implements PrivateMessageService {

    private static final String LIMIT_TIP = "对方回复前只能发送一条私信，请耐心等待对方回复";

    private final UserMapper userMapper;
    private final ItemMapper itemMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PrivateMessageVO send(String username, PrivateMessageSendRequest request) {
        User sender = requireUser(username);
        if (Objects.equals(sender.getId(), request.getReceiverId())) {
            throw new BusinessException(400, "不能给自己发送私信");
        }
        User receiver = userMapper.selectById(request.getReceiverId());
        if (receiver == null || (receiver.getStatus() != null && receiver.getStatus() != 1)) {
            throw new BusinessException(404, "接收用户不存在或已被停用");
        }

        Item linkedItem = null;
        if (request.getItemId() != null) {
            linkedItem = itemMapper.selectById(request.getItemId());
            if (linkedItem == null) {
                throw new BusinessException(404, "关联商品不存在");
            }
        }

        // 核心规则：对方从未回复过我时，我最多只能发 1 条私信
        long targetRepliedCount = count(Wrappers.<PrivateMessage>lambdaQuery()
                .eq(PrivateMessage::getSenderId, receiver.getId())
                .eq(PrivateMessage::getReceiverId, sender.getId()));
        long mySentCount = count(Wrappers.<PrivateMessage>lambdaQuery()
                .eq(PrivateMessage::getSenderId, sender.getId())
                .eq(PrivateMessage::getReceiverId, receiver.getId()));

        if (targetRepliedCount == 0 && mySentCount >= 1) {
            throw new BusinessException(400, LIMIT_TIP);
        }

        PrivateMessage pm = new PrivateMessage();
        pm.setSenderId(sender.getId());
        pm.setReceiverId(receiver.getId());
        pm.setItemId(request.getItemId());
        pm.setContent(request.getContent().trim());
        pm.setIsRead(0);
        save(pm);

        Map<Long, User> userMap = Map.of(sender.getId(), sender, receiver.getId(), receiver);
        Map<Long, Item> itemMap = linkedItem != null ? Map.of(linkedItem.getId(), linkedItem) : Collections.emptyMap();
        return toVO(pm, sender.getId(), userMap, itemMap);
    }

    @Override
    public List<ConversationVO> listConversations(String username) {
        User me = requireUser(username);
        List<PrivateMessage> all = list(Wrappers.<PrivateMessage>lambdaQuery()
                .eq(PrivateMessage::getSenderId, me.getId())
                .or()
                .eq(PrivateMessage::getReceiverId, me.getId())
                .orderByDesc(PrivateMessage::getId));

        if (all.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, List<PrivateMessage>> grouped = new LinkedHashMap<>();
        for (PrivateMessage pm : all) {
            Long peerId = Objects.equals(pm.getSenderId(), me.getId()) ? pm.getReceiverId() : pm.getSenderId();
            grouped.computeIfAbsent(peerId, k -> new ArrayList<>()).add(pm);
        }

        Set<Long> peerIds = grouped.keySet();
        Map<Long, User> peerMap = userMapper.selectBatchIds(peerIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));

        List<ConversationVO> result = new ArrayList<>(grouped.size());
        for (Map.Entry<Long, List<PrivateMessage>> entry : grouped.entrySet()) {
            Long peerId = entry.getKey();
            List<PrivateMessage> msgs = entry.getValue();
            PrivateMessage latest = msgs.get(0);

            long unread = 0L;
            long mySent = 0L;
            long peerReplied = 0L;
            for (PrivateMessage m : msgs) {
                if (Objects.equals(m.getSenderId(), me.getId())) {
                    mySent++;
                } else {
                    peerReplied++;
                    if (Objects.equals(m.getIsRead(), 0)) {
                        unread++;
                    }
                }
            }

            ConversationVO vo = new ConversationVO();
            vo.setPeerUserId(peerId);
            User peer = peerMap.get(peerId);
            if (peer != null) {
                vo.setPeerNickname(displayName(peer));
                vo.setPeerAvatar(peer.getAvatar());
            }
            vo.setLastContent(latest.getContent());
            vo.setLastTime(latest.getCreateTime());
            vo.setUnreadCount(unread);
            vo.setCanSend(peerReplied > 0 || mySent == 0);
            result.add(vo);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PrivateChatVO getChatWith(String username, Long peerUserId) {
        User me = requireUser(username);
        if (Objects.equals(me.getId(), peerUserId)) {
            throw new BusinessException(400, "不能查看与自己的私信会话");
        }
        User peer = userMapper.selectById(peerUserId);
        if (peer == null) {
            throw new BusinessException(404, "对方用户不存在");
        }

        // 打开聊天窗口时自动将对方发给我的未读私信全部标为已读
        update(Wrappers.<PrivateMessage>lambdaUpdate()
                .eq(PrivateMessage::getSenderId, peerUserId)
                .eq(PrivateMessage::getReceiverId, me.getId())
                .eq(PrivateMessage::getIsRead, 0)
                .set(PrivateMessage::getIsRead, 1));

        List<PrivateMessage> msgs = list(Wrappers.<PrivateMessage>lambdaQuery()
                .and(w -> w.eq(PrivateMessage::getSenderId, me.getId()).eq(PrivateMessage::getReceiverId, peerUserId))
                .or(w -> w.eq(PrivateMessage::getSenderId, peerUserId).eq(PrivateMessage::getReceiverId, me.getId()))
                .orderByAsc(PrivateMessage::getId));

        long mySent = 0L;
        long peerReplied = 0L;
        for (PrivateMessage m : msgs) {
            if (Objects.equals(m.getSenderId(), me.getId())) {
                mySent++;
            } else {
                peerReplied++;
            }
        }
        boolean canSend = peerReplied > 0 || mySent == 0;

        Set<Long> itemIds = msgs.stream().map(PrivateMessage::getItemId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, Item> itemMap = itemIds.isEmpty() ? Collections.emptyMap() :
                itemMapper.selectBatchIds(itemIds).stream()
                        .collect(Collectors.toMap(Item::getId, Function.identity(), (a, b) -> a));
        Map<Long, User> userMap = Map.of(me.getId(), me, peer.getId(), peer);

        PrivateChatVO chat = new PrivateChatVO();
        chat.setPeerUserId(peer.getId());
        chat.setPeerNickname(displayName(peer));
        chat.setPeerAvatar(peer.getAvatar());
        chat.setCanSend(canSend);
        chat.setSendTip(canSend ? "" : LIMIT_TIP);
        chat.setMessages(msgs.stream().map(m -> toVO(m, me.getId(), userMap, itemMap)).toList());
        return chat;
    }

    @Override
    public Long countUnread(String username) {
        User me = requireUser(username);
        return count(Wrappers.<PrivateMessage>lambdaQuery()
                .eq(PrivateMessage::getReceiverId, me.getId())
                .eq(PrivateMessage::getIsRead, 0));
    }

    private PrivateMessageVO toVO(PrivateMessage pm, Long myId, Map<Long, User> userMap, Map<Long, Item> itemMap) {
        PrivateMessageVO vo = new PrivateMessageVO();
        BeanUtils.copyProperties(pm, vo);
        vo.setIsMine(Objects.equals(pm.getSenderId(), myId));
        User sender = userMap.get(pm.getSenderId());
        if (sender != null) {
            vo.setSenderNickname(displayName(sender));
            vo.setSenderAvatar(sender.getAvatar());
        }
        if (pm.getItemId() != null) {
            Item item = itemMap.get(pm.getItemId());
            if (item != null) {
                vo.setItemTitle(item.getTitle());
                vo.setItemCover(item.getCoverImage());
                vo.setItemPrice(item.getPrice());
            }
        }
        return vo;
    }

    private String displayName(User user) {
        return StringUtils.hasText(user.getNickname()) ? user.getNickname() : user.getUsername();
    }

    private User requireUser(String username) {
        User user = userMapper.selectByUsername(username);
        if (user == null) {
            throw new BusinessException(401, "用户不存在，请重新登录");
        }
        return user;
    }
}
