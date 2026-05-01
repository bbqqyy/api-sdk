package com.bqy.apiclient.exception;

/**
 * API 客户端异常
 */
public class ApiClientException extends RuntimeException {

    private final int code;

    public ApiClientException(int code, String message) {
        super(message);
        this.code = code;
    }

    public ApiClientException(String message) {
        super(message);
        this.code = -1;
    }

    public ApiClientException(String message, Throwable cause) {
        super(message, cause);
        this.code = -1;
    }

    public int getCode() {
        return code;
    }
}

