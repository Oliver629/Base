package com.base.boot.exception;

/**
 * 业务异常：用于「用户名已存在」「数据不存在」这类可预期的业务错误。
 * 不要用它抛系统级错误，系统错误交给全局异常处理器统一兜底。
 */
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int code;

    public BusinessException(String message) {
        this(500, message);
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
