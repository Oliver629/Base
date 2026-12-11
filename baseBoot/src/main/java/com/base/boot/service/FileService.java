package com.base.boot.service;

import org.springframework.web.multipart.MultipartFile;

public interface FileService {

    /** 上传成功返回可访问 URL，如 /uploads/xxx.png */
    String upload(MultipartFile file);
}
