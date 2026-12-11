package com.th.common.core.exception;

import com.th.common.core.http.HttpStatus;
import lombok.Getter;

/**
 * 业务异常类
 */
public class ServiceException extends RuntimeException {
    @Getter
    private final HttpStatus httpStatus;

    /**
     * 业务错误码，为空时由 HTTP 状态码兜底
     */
    @Getter
    private final Integer code;

    public ServiceException(String message) {
        super(message);
        this.httpStatus = HttpStatus.BAD_REQUEST;
        this.code = null;
    }

    public ServiceException(Integer code, String message) {
        super(message);
        this.httpStatus = HttpStatus.BAD_REQUEST;
        this.code = code;
    }

    public ServiceException(HttpStatus httpStatus) {
        super(httpStatus.getMessage());
        this.httpStatus = httpStatus;
        this.code = null;
    }

    public ServiceException(HttpStatus httpStatus, String message) {
        super(message);
        this.httpStatus = httpStatus;
        this.code = null;
    }

    public ServiceException(HttpStatus httpStatus, Throwable cause) {
        super(cause);
        this.httpStatus = httpStatus;
        this.code = null;
    }

    public ServiceException(Throwable cause) {
        super(cause);
        this.httpStatus = HttpStatus.BAD_REQUEST;
        this.code = null;
    }

    @Override
    public Throwable fillInStackTrace() {
        // 异常仅承载提示文本、按控制流使用，堆栈没有诊断价值，跳过采集避免无谓开销
        return this;
    }
}
