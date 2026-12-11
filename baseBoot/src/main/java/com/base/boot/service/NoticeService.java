package com.base.boot.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.base.boot.dto.NoticeQuery;
import com.base.boot.entity.Notice;

public interface NoticeService extends IService<Notice> {

    IPage<Notice> pageNotices(NoticeQuery query, Page<Notice> page);
}
