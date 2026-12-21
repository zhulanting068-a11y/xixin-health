package com.neusoft.xixin.common;

/** 业务异常：由 GlobalExceptionHandler 统一转成中文提示，不返回堆栈。 */
public class BizException extends RuntimeException {

    private final int code;

    public BizException(String message) {
        super(message);
        this.code = 400;
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() { return code; }
}
