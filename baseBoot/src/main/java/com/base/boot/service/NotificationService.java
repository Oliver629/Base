package com.base.boot.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.base.boot.entity.Notification;

public interface NotificationService extends IService<Notification> {

    /** 发送一条站内消息通知（userId 为空时自动忽略）。 */
    void send(Long userId, String type, String title, String content, String bizId);

    /** 查询当前登录用户的未读消息数量。 */
    Long countUnread(String username);

    /** 分页查询当前登录用户的站内消息列表（isRead 可选筛选 0/1）。 */
    IPage<Notification> pageMyNotifications(String username, Integer isRead, Page<Notification> page);

    /** 将指定消息标记为已读。 */
    boolean markRead(String username, Long id);

    /** 一键将当前登录用户的全部未读消息标记为已读。 */
    boolean markAllRead(String username);
}
