package com.bqy.apiclient.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/**
 * Open API 平台的统一响应格式
 *
 * <p>对应 open-api-backend 中的 ApiResponse 结构
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ApiResponse<T> {

    /** 响应码，0 表示成功 */
    private int code;

    /** 响应消息 */
    private String message;

    /** 响应数据 */
    private T data;

    /**
     * 是否成功
     */
    public boolean isSuccess() {
        return code == 0 || code == 200;
    }
}

