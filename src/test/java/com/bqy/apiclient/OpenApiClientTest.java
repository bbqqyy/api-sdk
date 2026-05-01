package com.bqy.apiclient;

import com.bqy.apiclient.client.OpenApiClient;
import com.bqy.apiclient.config.OpenApiClientConfig;
import com.bqy.apiclient.exception.ApiClientException;

import java.util.Map;

/**
 * Open API 客户端测试类
 *
 * <p>测试前请确保：
 * <ol>
 *   <li>open-api-backend 主服务运行在 http://localhost:8080</li>
 *   <li>api-provider 服务运行在 http://localhost:8081</li>
 *   <li>数据库已导入 test_data.sql 测试数据</li>
 * </ol>
 *
 * <p>测试账号信息（来自 test_data.sql）：
 * <ul>
 *   <li>调用者账号: caller_user / test123456</li>
 *   <li>AccessKey: ak_caller_test_access_key_001</li>
 *   <li>SecretKey: sk_caller_test_secret_key_001</li>
 * </ul>
 */
public class OpenApiClientTest {

    // ===== 配置区域（根据实际环境修改）=====
    private static final String BASE_URL = "http://localhost:8080";
    private static final String ACCESS_KEY = "ak_caller_test_access_key_001";
    private static final String SECRET_KEY = "sk_caller_test_secret_key_001";

    public static void main(String[] args) {
        System.out.println("=".repeat(60));
        System.out.println("  Open API Client SDK 测试");
        System.out.println("=".repeat(60));

        // 创建配置
        OpenApiClientConfig config = new OpenApiClientConfig();
        config.setBaseUrl(BASE_URL);
        config.setAccessKey(ACCESS_KEY);
        config.setSecretKey(SECRET_KEY);

        // 创建客户端
        OpenApiClient client = new OpenApiClient(config);

        // 运行所有测试
        testRandomNumber(client);
        testReverseText(client);
        testIpInfo(client);
        testMathAdd(client);
        testHello(client);

        System.out.println("\n" + "=".repeat(60));
        System.out.println("  所有测试完成！");
        System.out.println("=".repeat(60));
    }

    /**
     * 测试 1：随机数生成接口（GET，apiId=1）
     */
    static void testRandomNumber(OpenApiClient client) {
        System.out.println("\n【测试1】随机数生成接口 (GET apiId=1)");
        try {
            Map<String, Object> result = client.randomNumber(1, 100);
            System.out.println("  ✅ 成功！结果: " + result);
            System.out.println("  生成的随机数: " + result.get("result"));
        } catch (ApiClientException e) {
            System.out.println("  ❌ 失败！code=" + e.getCode() + ", message=" + e.getMessage());
        } catch (Exception e) {
            System.out.println("  ❌ 异常: " + e.getMessage());
        }
    }

    /**
     * 测试 2：文本翻转接口（POST，apiId=2）
     */
    static void testReverseText(OpenApiClient client) {
        System.out.println("\n【测试2】文本翻转接口 (POST apiId=2)");
        try {
            Map<String, Object> result = client.reverseText("Hello, Open API Platform!");
            System.out.println("  ✅ 成功！结果: " + result);
            System.out.println("  原文: " + result.get("original"));
            System.out.println("  翻转: " + result.get("reversed"));
        } catch (ApiClientException e) {
            System.out.println("  ❌ 失败！code=" + e.getCode() + ", message=" + e.getMessage());
        } catch (Exception e) {
            System.out.println("  ❌ 异常: " + e.getMessage());
        }
    }

    /**
     * 测试 3：IP信息查询接口（GET，apiId=3）
     */
    static void testIpInfo(OpenApiClient client) {
        System.out.println("\n【测试3】IP信息查询接口 (GET apiId=3)");
        try {
            Map<String, Object> result = client.ipInfo("192.168.1.100");
            System.out.println("  ✅ 成功！结果: " + result);
            System.out.println("  地区: " + result.get("country") + " - " + result.get("city"));
        } catch (ApiClientException e) {
            System.out.println("  ❌ 失败！code=" + e.getCode() + ", message=" + e.getMessage());
        } catch (Exception e) {
            System.out.println("  ❌ 异常: " + e.getMessage());
        }
    }

    /**
     * 测试 4：加法计算接口（GET，apiId=4）
     */
    static void testMathAdd(OpenApiClient client) {
        System.out.println("\n【测试4】加法计算接口 (GET apiId=4)");
        try {
            Map<String, Object> result = client.mathAdd(3.14, 2.86);
            System.out.println("  ✅ 成功！结果: " + result);
            System.out.println("  计算: " + result.get("expression"));
        } catch (ApiClientException e) {
            System.out.println("  ❌ 失败！code=" + e.getCode() + ", message=" + e.getMessage());
        } catch (Exception e) {
            System.out.println("  ❌ 异常: " + e.getMessage());
        }
    }

    /**
     * 测试 5：个性化问候接口（POST，apiId=5）
     */
    static void testHello(OpenApiClient client) {
        System.out.println("\n【测试5】个性化问候接口 (POST apiId=5)");
        try {
            Map<String, Object> result = client.hello("开发者", "zh");
            System.out.println("  ✅ 成功！结果: " + result);
            System.out.println("  问候语: " + result.get("greeting"));
        } catch (ApiClientException e) {
            System.out.println("  ❌ 失败！code=" + e.getCode() + ", message=" + e.getMessage());
        } catch (Exception e) {
            System.out.println("  ❌ 异常: " + e.getMessage());
        }
    }
}

