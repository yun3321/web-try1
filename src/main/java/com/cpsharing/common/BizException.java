package com.cpsharing.common;

/** 业务异常：controller 层不用再写一堆 if-else 返错 */
public class BizException extends RuntimeException {
    private final int code;

    public BizException(String message) {
        this(500, message);
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
