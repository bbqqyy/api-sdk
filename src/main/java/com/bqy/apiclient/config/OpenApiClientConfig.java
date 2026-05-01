package com.bqy.apiclient.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Open API 客户端配置属性
 *
 * <p>在 Spring Boot 项目的 application.properties / application.yml 中配置：
 * <pre>
 * # application.properties
 * open-api.client.base-url=http://localhost:8080
 * open-api.client.access-key=ak_xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
 * open-api.client.secret-key=sk_yyyyyyyyyyyyyyyyyyyyyyyyyyyyyyyy
 * open-api.client.session-id=              # 可选，优先使用 session 认证
 * open-api.client.connect-timeout=5000     # 连接超时（毫秒），默认 5000
 * open-api.client.read-timeout=30000       # 读取超时（毫秒），默认 30000
 * </pre>
 *
 * <p>或 application.yml:
 * <pre>
 * open-api:
 *   client:
 *     base-url: http://localhost:8080
 *     access-key: ak_xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
 *     secret-key: sk_yyyyyyyyyyyyyyyyyyyyyyyyyyyyyyyy
 * </pre>
 */
@Data
@ConfigurationProperties(prefix = "open-api.client")
public class OpenApiClientConfig {

    /**
     * Open API 平台地址，例如 http://localhost:8080
     */
    private String baseUrl = "http://localhost:8080";

    /**
     * 用户 AccessKey（从平台注册后获取）
     * 用于 API Key 认证调用（/invoke-with-key/{apiId}）
     */
    private String accessKey;

    /**
     * 用户 SecretKey（从平台注册后获取）
     * 用于生成 HMAC-SHA256 签名
     */
    private String secretKey;

    /**
     * 可选：Session 认证方式下的 Session Cookie 值
     * 若设置此项，则优先使用 Session 认证（/invoke/{apiId}）
     */
    private String sessionId;

    /**
     * 连接超时时间（毫秒），默认 5000
     */
    private int connectTimeout = 5000;

    /**
     * 读取超时时间（毫秒），默认 30000
     */
    private int readTimeout = 30000;

    /**
     * 是否优先使用 Session 认证（而非 API Key 认证）
     * 如果 sessionId 不为空，会自动切换为 session 认证
     */
    public boolean useSessionAuth() {
        return sessionId != null && !sessionId.isBlank();
    }
}

