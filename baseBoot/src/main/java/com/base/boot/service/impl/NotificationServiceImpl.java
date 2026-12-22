package com.base.boot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.base.boot.entity.Notification;
import com.base.boot.entity.User;
import com.base.boot.exception.BusinessException;
import com.base.boot.mapper.NotificationMapper;
import com.base.boot.mapper.UserMapper;
import com.base.boot.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl extends ServiceImpl<NotificationMapper, Notification> implements NotificationService {

    private final UserMapper userMapper;

    @Override
    public void send(Long userId, String type, String title, String content, String bizId) {
        if (userId == null) {
            return;
        }
        try {
            Notification n = new Notification();
            n.setUserId(userId);
            n.setType(type);
            n.setTitle(title);
            n.setContent(content);
            n.setBizId(bizId);
            n.setIsRead(0);
            save(n);
        } catch (Exception e) {
            // 站内消息写入失败不影响主交易/留言流程
            log.warn("发送站内消息失败 userId={} title={}: {}", userId, title, e.getMessage());
        }
    }

    @Override
    public Long countUnread(String username) {
        User user = requireUser(username);
        return count(Wrappers.<Notification>lambdaQuery()
                .eq(Notification::getUserId, user.getId())
                .eq(Notification::getIsRead, 0));
    }

    @Override
    public IPage<Notification> pageMyNotifications(String username, Integer isRead, Page<Notification> page) {
        User user = requireUser(username);
        LambdaQueryWrapper<Notification> wrapper = Wrappers.<Notification>lambdaQuery()
                .eq(Notification::getUserId, user.getId())
                .eq(isRead != null, Notification::getIsRead, isRead)
                .orderByDesc(Notification::getId);
        return baseMapper.selectPage(page, wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean markRead(String username, Long id) {
        User user = requireUser(username);
        Notification n = getById(id);
        if (n == null) {
            throw new BusinessException(404, "消息不存在");
        }
        if (!Objects.equals(n.getUserId(), user.getId())) {
            throw new BusinessException(403, "无权操作他人消息");
        }
        if (Objects.equals(n.getIsRead(), 1)) {
            return true;
        }
        return update(Wrappers.<Notification>lambdaUpdate()
                .eq(Notification::getId, id)
                .set(Notification::getIsRead, 1));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean markAllRead(String username) {
        User user = requireUser(username);
        update(Wrappers.<Notification>lambdaUpdate()
                .eq(Notification::getUserId, user.getId())
                .eq(Notification::getIsRead, 0)
                .set(Notification::getIsRead, 1));
        return true;
    }

    private User requireUser(String username) {
        User user = userMapper.selectByUsername(username);
        if (user == null) {
            throw new BusinessException(401, "用户不存在，请重新登录");
        }
        return user;
    }
}
