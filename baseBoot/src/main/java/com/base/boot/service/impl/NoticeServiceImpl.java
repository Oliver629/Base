package com.base.boot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.base.boot.dto.NoticeQuery;
import com.base.boot.entity.Notice;
import com.base.boot.mapper.NoticeMapper;
import com.base.boot.service.NoticeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@Service
public class NoticeServiceImpl extends ServiceImpl<NoticeMapper, Notice> implements NoticeService {

    @Override
    public IPage<Notice> pageNotices(NoticeQuery query, Page<Notice> page) {
        LambdaQueryWrapper<Notice> wrapper = Wrappers.lambdaQuery();
        wrapper.like(StringUtils.hasText(query.getTitle()), Notice::getTitle, query.getTitle())
                .eq(query.getType() != null, Notice::getType, query.getType())
                .eq(query.getStatus() != null, Notice::getStatus, query.getStatus())
                .orderByDesc(Notice::getId);
        return baseMapper.selectPage(page, wrapper);
    }

    /** 发布时自动补发布时间，避免前端每次都传。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(Notice entity) {
        if (entity.getStatus() != null && entity.getStatus() == 1 && entity.getPublishTime() == null) {
            entity.setPublishTime(LocalDateTime.now());
        }
        return super.save(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateById(Notice entity) {
        if (entity.getStatus() != null && entity.getStatus() == 1 && entity.getPublishTime() == null) {
            entity.setPublishTime(LocalDateTime.now());
        }
        return super.updateById(entity);
    }
}
