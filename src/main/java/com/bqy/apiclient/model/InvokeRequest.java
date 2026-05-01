package com.bqy.apiclient.model;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

/**
 * API 调用请求封装
 */
@Data
@Builder
public class InvokeRequest {

    /**
     * API ID（对应数据库中的 api_info.id）
     */
    private Long apiId;

    /**
     * 请求参数（GET 请求作为 QueryString，POST 请求作为 RequestBody）
     */
    private Map<String, Object> params;
}

