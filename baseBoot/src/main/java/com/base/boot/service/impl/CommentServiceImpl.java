package com.base.boot.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.base.boot.dto.CommentCreateRequest;
import com.base.boot.entity.Comment;
import com.base.boot.entity.Item;
import com.base.boot.entity.User;
import com.base.boot.exception.BusinessException;
import com.base.boot.mapper.CommentMapper;
import com.base.boot.mapper.ItemMapper;
import com.base.boot.mapper.UserMapper;
import com.base.boot.service.CommentService;
import com.base.boot.service.NotificationService;
import com.base.boot.vo.CommentVO;
import lombok.RequiredArgsConstructor;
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
public class CommentServiceImpl extends ServiceImpl<CommentMapper, Comment> implements CommentService {

    private final ItemMapper itemMapper;
    private final UserMapper userMapper;
    private final NotificationService notificationService;

    @Override
    public List<CommentVO> listByItem(Long itemId) {
        Item item = itemMapper.selectById(itemId);
        if (item == null) {
            return Collections.emptyList();
        }

        List<Comment> all = list(Wrappers.<Comment>lambdaQuery()
                .eq(Comment::getItemId, itemId)
                .orderByAsc(Comment::getId));
        if (all.isEmpty()) {
            return Collections.emptyList();
        }

        Set<Long> userIds = all.stream().map(Comment::getUserId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, User> userMap = userIds.isEmpty() ? Collections.emptyMap() :
                userMapper.selectBatchIds(userIds).stream()
                        .collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));

        Map<Long, CommentVO> topMap = new LinkedHashMap<>();
        List<Comment> replies = new ArrayList<>();
        for (Comment c : all) {
            if (c.getParentId() == null || c.getParentId() == 0L) {
                CommentVO vo = toVO(c, item.getSellerId(), userMap);
                vo.setReplies(new ArrayList<>());
                topMap.put(c.getId(), vo);
            } else {
                replies.add(c);
            }
        }

        for (Comment r : replies) {
            CommentVO parentVo = topMap.get(r.getParentId());
            if (parentVo != null) {
                parentVo.getReplies().add(toVO(r, item.getSellerId(), userMap));
            }
        }

        // 一级留言按最新时间倒序展示，楼内回复保持时间正序
        List<CommentVO> result = new ArrayList<>(topMap.values());
        Collections.reverse(result);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommentVO createComment(String username, CommentCreateRequest request) {
        User currentUser = requireUser(username);
        Item item = itemMapper.selectById(request.getItemId());
        if (item == null) {
            throw new BusinessException(404, "商品不存在");
        }

        long parentId = 0L;
        Comment parent = null;
        if (request.getParentId() != null && request.getParentId() > 0) {
            parent = getById(request.getParentId());
            if (parent == null || !Objects.equals(parent.getItemId(), request.getItemId())) {
                throw new BusinessException(400, "回复的原留言不存在");
            }
            // 统一归属到二级结构，便于前端渲染
            parentId = (parent.getParentId() == null || parent.getParentId() == 0L)
                    ? parent.getId()
                    : parent.getParentId();
        }

        Comment comment = new Comment();
        comment.setItemId(request.getItemId());
        comment.setUserId(currentUser.getId());
        comment.setParentId(parentId);
        comment.setContent(request.getContent().trim());
        save(comment);

        String senderName = StringUtils.hasText(currentUser.getNickname()) ? currentUser.getNickname() : currentUser.getUsername();
        if (parent != null) {
            if (!Objects.equals(parent.getUserId(), currentUser.getId())) {
                notificationService.send(parent.getUserId(), "COMMENT", "收到新的留言回复",
                        senderName + " 回复了你在「" + item.getTitle() + "」下的留言",
                        String.valueOf(item.getId()));
            }
        } else if (!Objects.equals(item.getSellerId(), currentUser.getId())) {
            notificationService.send(item.getSellerId(), "COMMENT", "商品收到新留言",
                    senderName + " 在你的商品「" + item.getTitle() + "」下发表了咨询留言",
                    String.valueOf(item.getId()));
        }

        CommentVO vo = toVO(comment, item.getSellerId(), Map.of(currentUser.getId(), currentUser));
        if (parentId == 0L) {
            vo.setReplies(Collections.emptyList());
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteComment(String username, Long id) {
        User currentUser = requireUser(username);
        Comment comment = getById(id);
        if (comment == null) {
            throw new BusinessException(404, "留言不存在");
        }

        Item item = itemMapper.selectById(comment.getItemId());
        boolean isAuthor = Objects.equals(comment.getUserId(), currentUser.getId());
        boolean isSeller = item != null && Objects.equals(item.getSellerId(), currentUser.getId());
        if (!isAuthor && !isSeller && !isAdmin(currentUser.getId())) {
            throw new BusinessException(403, "仅留言本人、商品卖家或管理员可删除该留言");
        }

        if (comment.getParentId() == null || comment.getParentId() == 0L) {
            remove(Wrappers.<Comment>lambdaQuery().eq(Comment::getParentId, id));
        }
        return removeById(id);
    }

    private CommentVO toVO(Comment comment, Long sellerId, Map<Long, User> userMap) {
        CommentVO vo = new CommentVO();
        vo.setId(comment.getId());
        vo.setItemId(comment.getItemId());
        vo.setUserId(comment.getUserId());
        vo.setParentId(comment.getParentId());
        vo.setContent(comment.getContent());
        vo.setCreateTime(comment.getCreateTime());
        vo.setIsSeller(sellerId != null && Objects.equals(comment.getUserId(), sellerId));

        User user = userMap.get(comment.getUserId());
        if (user != null) {
            vo.setUserNickname(StringUtils.hasText(user.getNickname()) ? user.getNickname() : user.getUsername());
            vo.setUserAvatar(user.getAvatar());
        }
        return vo;
    }

    private User requireUser(String username) {
        User user = userMapper.selectByUsername(username);
        if (user == null) {
            throw new BusinessException(401, "用户不存在，请重新登录");
        }
        return user;
    }

    private boolean isAdmin(Long userId) {
        return userMapper.selectRolesByUserId(userId).stream()
                .anyMatch(role -> "ADMIN".equals(role.getRoleCode()));
    }
}
