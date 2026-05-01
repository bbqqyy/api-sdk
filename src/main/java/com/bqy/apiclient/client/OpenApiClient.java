package com.bqy.apiclient.client;

import cn.hutool.core.util.IdUtil;
import cn.hutool.json.JSONUtil;
import com.bqy.apiclient.config.OpenApiClientConfig;
import com.bqy.apiclient.exception.ApiClientException;
import com.bqy.apiclient.model.ApiResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

/**
 * Open API 平台客户端
 *
 * <p>提供两种调用方式：
 * <ol>
 *   <li><b>Session 认证</b>：需要设置 sessionId（通过登录获取），调用 {@code /apiInfo/invoke/{apiId}}</li>
 *   <li><b>API Key 认证</b>：使用 AccessKey + SecretKey 生成签名，调用 {@code /apiInfo/invoke-with-key/{apiId}}</li>
 * </ol>
 *
 * <p><b>快速使用示例：</b>
 * <pre>{@code
 * // 创建配置
 * OpenApiClientConfig config = new OpenApiClientConfig();
 * config.setBaseUrl("http://localhost:8080");
 * config.setAccessKey("ak_caller_test_access_key_001");
 * config.setSecretKey("sk_caller_test_secret_key_001");
 *
 * // 创建客户端
 * OpenApiClient client = new OpenApiClient(config);
 *
 * // 调用接口（方式1：API Key 认证）
 * Map<String, Object> params = new HashMap<>();
 * params.put("min", 1);
 * params.put("max", 100);
 * Object result = client.invoke(1L, params);
 * System.out.println("随机数结果: " + result);
 *
 * // 调用接口（方式2：Session 认证，需先登录）
 * config.setSessionId("your-session-id");
 * Object result2 = client.invokeWithSession(1L, params);
 * }</pre>
 *
 * @author bianqingyun
 */
@Slf4j
public class OpenApiClient {

    private static final String HMAC_SHA256 = "HmacSHA256";

    private final OpenApiClientConfig config;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    /**
     * 使用配置构建客户端
     */
    public OpenApiClient(OpenApiClientConfig config) {
        this.config = config;
        this.restTemplate = buildRestTemplate();
        this.objectMapper = new ObjectMapper();
    }

    // ======================================================================
    // 核心调用方法（API Key 认证）
    // ======================================================================

    /**
     * 使用 API Key 认证调用接口（推荐）
     *
     * @param apiId  接口 ID（对应 open-api 平台数据库中的 api_info.id）
     * @param params 请求参数（GET 请求作为 QueryString，POST 作为 RequestBody）
     * @return 接口返回的 data 字段内容
     * @throws ApiClientException 调用失败时抛出
     */
    public Object invoke(Long apiId, Map<String, Object> params) {
        validateConfig();
        String path = "/apiInfo/invoke-with-key/" + apiId;
        String url = config.getBaseUrl() + path;

        // 根据平台 API 方法决定调用方式（此处 SDK 统一使用 GET 探测，POST 传参）
        // 实际应根据 api_info.method 判断，这里简化：有 params 用 POST，无 params 用 GET
        boolean isPostLike = params != null && !params.isEmpty()
                && isLikelyPostApi(params);

        try {
            if (isPostLike) {
                return invokeWithKeyPost(apiId, path, url, params);
            } else {
                return invokeWithKeyGet(apiId, path, url, params);
            }
        } catch (ApiClientException e) {
            throw e;
        } catch (Exception e) {
            throw new ApiClientException("API 调用失败: " + e.getMessage(), e);
        }
    }

    /**
     * 使用 API Key 认证，强制 GET 请求方式调用
     */
    public Object invokeGet(Long apiId, Map<String, Object> params) {
        validateConfig();
        String path = "/apiInfo/invoke-with-key/" + apiId;
        String url = config.getBaseUrl() + path;
        return invokeWithKeyGet(apiId, path, url, params);
    }

    /**
     * 使用 API Key 认证，强制 POST 请求方式调用
     */
    public Object invokePost(Long apiId, Map<String, Object> params) {
        validateConfig();
        String path = "/apiInfo/invoke-with-key/" + apiId;
        String url = config.getBaseUrl() + path;
        return invokeWithKeyPost(apiId, path, url, params);
    }

    // ======================================================================
    // Session 认证调用方法
    // ======================================================================

    /**
     * 使用 Session 认证调用接口（需要先登录获取 Session ID）
     *
     * @param apiId  接口 ID
     * @param params 请求参数
     * @return 接口返回的 data 字段内容
     */
    public Object invokeWithSession(Long apiId, Map<String, Object> params) {
        if (config.getSessionId() == null || config.getSessionId().isBlank()) {
            throw new ApiClientException("Session 认证需要先设置 sessionId");
        }

        String url = config.getBaseUrl() + "/apiInfo/invoke/" + apiId;
        String body = params != null ? JSONUtil.toJsonStr(params) : "{}";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Cookie", "SESSION=" + config.getSessionId());

        HttpEntity<String> entity = new HttpEntity<>(body, headers);
        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.POST, entity, String.class);
            return parseResponse(response.getBody());
        } catch (HttpStatusCodeException e) {
            throw new ApiClientException(e.getStatusCode().value(),
                    "HTTP 错误 " + e.getStatusCode() + ": " + e.getResponseBodyAsString());
        }
    }

    // ======================================================================
    // 登录相关（Session 认证辅助）
    // ======================================================================

    /**
     * 登录到 Open API 平台，获取 Session ID
     *
     * @param userAccount  账号
     * @param userPassword 密码
     * @return Session ID（保存后可用于 invokeWithSession）
     */
    public String login(String userAccount, String userPassword) {
        String url = config.getBaseUrl() + "/user/login";

        String body = JSONUtil.toJsonStr(Map.of(
                "userAccount", userAccount,
                "userPassword", userPassword
        ));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> entity = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.POST, entity, String.class);

            // 提取 SESSION Cookie
            MultiValueMap<String, String> responseHeaders = new LinkedMultiValueMap<>();
            response.getHeaders().forEach((k, v) -> responseHeaders.addAll(k, v));

            String setCookie = response.getHeaders().getFirst(HttpHeaders.SET_COOKIE);
            if (setCookie != null) {
                // 解析 SESSION=xxxxx; Path=/; ...
                for (String part : setCookie.split(";")) {
                    String trimmed = part.trim();
                    if (trimmed.startsWith("SESSION=") || trimmed.startsWith("JSESSIONID=")) {
                        String sessionId = trimmed.split("=", 2)[1];
                        config.setSessionId(sessionId);
                        log.info("登录成功，SESSION={}", sessionId);
                        return sessionId;
                    }
                }
            }

            // 如果没有 Set-Cookie，尝试从响应体中解析（Spring Session Redis 方式）
            log.warn("登录响应中未找到 Set-Cookie 头，请检查服务端 Session 配置");
            return null;
        } catch (HttpStatusCodeException e) {
            throw new ApiClientException("登录失败: " + e.getResponseBodyAsString());
        }
    }

    // ======================================================================
    // 私有方法
    // ======================================================================

    /**
     * GET 请求（API Key 认证）
     */
    private Object invokeWithKeyGet(Long apiId, String path, String baseUrl,
                                     Map<String, Object> params) {
        long timestamp = System.currentTimeMillis();
        String nonce = IdUtil.fastSimpleUUID();
        String body = "";

        // 构建带参数的 URL
        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(baseUrl);
        if (params != null) {
            params.forEach((k, v) -> builder.queryParam(k, String.valueOf(v)));
        }
        URI uri = builder.build(true).toUri();

        String signature = generateSignature("GET", path, timestamp, nonce, body);

        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Access-Key", config.getAccessKey());
        headers.set("X-Signature", signature);
        headers.set("X-Timestamp", String.valueOf(timestamp));
        headers.set("X-Nonce", nonce);

        HttpEntity<Void> entity = new HttpEntity<>(headers);

        log.debug("API Key GET 请求: apiId={}, url={}", apiId, uri);

        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    uri, HttpMethod.GET, entity, String.class);
            return parseResponse(response.getBody());
        } catch (HttpStatusCodeException e) {
            throw new ApiClientException(e.getStatusCode().value(),
                    "调用失败 [" + e.getStatusCode() + "]: " + e.getResponseBodyAsString());
        }
    }

    /**
     * POST 请求（API Key 认证）
     */
    private Object invokeWithKeyPost(Long apiId, String path, String url,
                                      Map<String, Object> params) {
        long timestamp = System.currentTimeMillis();
        String nonce = IdUtil.fastSimpleUUID();
        String body = params != null ? JSONUtil.toJsonStr(params) : "{}";

        String signature = generateSignature("POST", path, timestamp, nonce, body);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Access-Key", config.getAccessKey());
        headers.set("X-Signature", signature);
        headers.set("X-Timestamp", String.valueOf(timestamp));
        headers.set("X-Nonce", nonce);

        HttpEntity<String> entity = new HttpEntity<>(body, headers);

        log.debug("API Key POST 请求: apiId={}, url={}, body={}", apiId, url, body);

        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.POST, entity, String.class);
            return parseResponse(response.getBody());
        } catch (HttpStatusCodeException e) {
            throw new ApiClientException(e.getStatusCode().value(),
                    "调用失败 [" + e.getStatusCode() + "]: " + e.getResponseBodyAsString());
        }
    }

    /**
     * 生成 HMAC-SHA256 签名
     *
     * <p>签名格式：METHOD\nPATH\nTIMESTAMP\nNONCE\nBODY
     */
    private String generateSignature(String method, String path, long timestamp,
                                      String nonce, String body) {
        try {
            String payload = method + "\n" + path + "\n" + timestamp + "\n" + nonce + "\n"
                    + (body == null ? "" : body);

            SecretKeySpec keySpec = new SecretKeySpec(
                    config.getSecretKey().getBytes(StandardCharsets.UTF_8), HMAC_SHA256);
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(keySpec);

            byte[] hmac = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hmac);
        } catch (Exception e) {
            throw new ApiClientException("签名生成失败: " + e.getMessage(), e);
        }
    }

    /**
     * 解析响应体，提取 data 字段
     */
    private Object parseResponse(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            return null;
        }
        try {
            ApiResponse<Object> apiResponse = objectMapper.readValue(
                    responseBody, new TypeReference<ApiResponse<Object>>() {});

            if (!apiResponse.isSuccess()) {
                throw new ApiClientException(apiResponse.getCode(), apiResponse.getMessage());
            }
            Object data = apiResponse.getData();
            // 如果 data 本身也是 ApiResponse 格式（嵌套响应），则递归解包
            if (data instanceof java.util.Map) {
                @SuppressWarnings("unchecked")
                java.util.Map<String, Object> dataMap = (java.util.Map<String, Object>) data;
                if (dataMap.containsKey("code") && dataMap.containsKey("data") && dataMap.containsKey("message")) {
                    Object innerCode = dataMap.get("code");
                    if (innerCode instanceof Integer && (((Integer) innerCode) == 0 || ((Integer) innerCode) == 200)) {
                        return dataMap.get("data");
                    } else if (innerCode instanceof Integer) {
                        throw new ApiClientException((Integer) innerCode, String.valueOf(dataMap.get("message")));
                    }
                }
            }
            return data;
        } catch (ApiClientException e) {
            throw e;
        } catch (Exception e) {
            log.warn("响应解析失败，直接返回原始响应: {}", responseBody);
            return responseBody;
        }
    }

    /**
     * 简单判断请求是否更像 POST（含有非简单类型的参数）
     * 仅用于自动模式下的请求方式选择，显式调用 invokeGet/invokePost 可跳过此判断
     */
    private boolean isLikelyPostApi(Map<String, Object> params) {
        // 如果参数中有复杂对象，用 POST
        for (Object value : params.values()) {
            if (value instanceof Map || value instanceof Iterable) {
                return true;
            }
        }
        return false;
    }

    /**
     * 校验配置有效性
     */
    private void validateConfig() {
        if (config == null) {
            throw new ApiClientException("OpenApiClientConfig 未配置");
        }
        if (config.getBaseUrl() == null || config.getBaseUrl().isBlank()) {
            throw new ApiClientException("baseUrl 不能为空");
        }
        if (config.getAccessKey() == null || config.getAccessKey().isBlank()) {
            throw new ApiClientException("accessKey 不能为空");
        }
        if (config.getSecretKey() == null || config.getSecretKey().isBlank()) {
            throw new ApiClientException("secretKey 不能为空");
        }
    }

    /**
     * 构建 RestTemplate（设置超时）
     */
    private RestTemplate buildRestTemplate() {
        // 使用默认 RestTemplate（生产环境可配置连接池）
        RestTemplate template = new RestTemplate();
        // 不抛出 4xx/5xx 异常，由 SDK 自己处理响应状态
        template.setErrorHandler(new org.springframework.web.client.DefaultResponseErrorHandler() {
            @Override
            public boolean hasError(org.springframework.http.client.ClientHttpResponse response)
                    throws java.io.IOException {
                return false;
            }
        });
        return template;
    }

    /**
     * 获取当前配置
     */
    public OpenApiClientConfig getConfig() {
        return config;
    }

    /**
     * 简便方法：调用随机数生成接口（apiId=1）
     */
    public Map<String, Object> randomNumber(int min, int max) {
        Object result = invokeGet(1L, Map.of("min", min, "max", max));
        return toMap(result);
    }

    /**
     * 简便方法：调用文本翻转接口（apiId=2）
     */
    public Map<String, Object> reverseText(String text) {
        Object result = invokePost(2L, Map.of("text", text));
        return toMap(result);
    }

    /**
     * 简便方法：调用 IP 信息查询接口（apiId=3）
     */
    public Map<String, Object> ipInfo(String ip) {
        Object result = invokeGet(3L, Map.of("ip", ip));
        return toMap(result);
    }

    /**
     * 简便方法：调用加法计算接口（apiId=4）
     */
    public Map<String, Object> mathAdd(double a, double b) {
        Object result = invokeGet(4L, Map.of("a", a, "b", b));
        return toMap(result);
    }

    /**
     * 简便方法：调用问候接口（apiId=5）
     */
    public Map<String, Object> hello(String name, String language) {
        Object result = invokePost(5L, Map.of("name", name, "language", language));
        return toMap(result);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> toMap(Object obj) {
        if (obj instanceof Map) {
            return (Map<String, Object>) obj;
        }
        throw new ApiClientException("响应格式不是 Map: " + obj);
    }
}

