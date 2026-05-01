package com.bqy.apiclient.config;

import com.bqy.apiclient.client.OpenApiClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Open API 客户端自动配置类
 *
 * <p>当引入此 SDK 后，Spring Boot 会自动创建 {@link OpenApiClient} Bean，
 * 只需在 application.properties 中配置相关属性即可直接注入使用：
 *
 * <pre>{@code
 * @Resource
 * private OpenApiClient openApiClient;
 * }</pre>
 */
@Configuration
@EnableConfigurationProperties(OpenApiClientConfig.class)
public class OpenApiClientAutoConfiguration {

    /**
     * 注册 OpenApiClient Bean
     *
     * <p>使用 {@code @ConditionalOnMissingBean} 保证用户可以自定义替换
     */
    @Bean
    @ConditionalOnMissingBean(OpenApiClient.class)
    public OpenApiClient openApiClient(OpenApiClientConfig config) {
        return new OpenApiClient(config);
    }
}

