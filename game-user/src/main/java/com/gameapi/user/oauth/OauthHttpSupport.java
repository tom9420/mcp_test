package com.gameapi.user.oauth;

import com.gameapi.user.constant.OauthEnvKeys;
import com.gameapi.user.service.OauthLoginFaults;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** 第三方官方校验地址的出站 HTTP。不按请求体里的 URL 拉取。 */
public final class OauthHttpSupport {

    private static final int HTTP_OK = 200;

    private static final int HTTP_REDIRECT = 300;

    private final HttpClient httpClient;

    /** 使用默认超时构造出站客户端。 */
    public OauthHttpSupport() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(OauthEnvKeys.HTTP_TIMEOUT_SECONDS))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    /**
     * GET 官方地址并返回响应体。
     *
     * @param url 官方 HTTPS 地址
     * @return 响应体
     */
    public String get(String url) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(OauthEnvKeys.HTTP_TIMEOUT_SECONDS))
                .GET()
                .build();
        return send(request);
    }

    /**
     * GET 并带 Bearer。
     *
     * @param url 官方 HTTPS 地址
     * @param bearer 访问令牌
     * @return 响应体
     */
    public String getBearer(String url, String bearer) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(OauthEnvKeys.HTTP_TIMEOUT_SECONDS))
                .header("Authorization", "Bearer " + bearer)
                .GET()
                .build();
        return send(request);
    }

    /**
     * POST 表单到官方换票地址。
     *
     * @param url 官方 HTTPS 地址
     * @param form 已编码表单
     * @return 响应体
     */
    public String postForm(String url, String form) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(OauthEnvKeys.HTTP_TIMEOUT_SECONDS))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();
        return send(request);
    }

    /**
     * URL 编码。
     *
     * @param value 原始值
     * @return 编码结果
     */
    public static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    /**
     * 读取 JSON 字符串字段。找不到时返回 null。
     *
     * @param json JSON 文本
     * @param field 字段名
     * @return 字段值
     */
    public static String jsonString(String json, String field) {
        if (json == null || field == null) {
            return null;
        }
        String key = "\"" + field + "\"";
        int keyAt = json.indexOf(key);
        if (keyAt < 0) {
            return null;
        }
        int colon = json.indexOf(':', keyAt + key.length());
        if (colon < 0) {
            return null;
        }
        int quote = json.indexOf('"', colon + 1);
        if (quote < 0) {
            return null;
        }
        int end = json.indexOf('"', quote + 1);
        if (end < 0) {
            return null;
        }
        return json.substring(quote + 1, end);
    }

    /**
     * 读取环境变量，空白视为未配置。
     *
     * @param key 环境变量名
     * @return 配置值，未配置时返回 null
     */
    public static String env(String key) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    /**
     * 要求环境变量已配置。
     *
     * @param key 环境变量名
     * @return 配置值
     */
    public static String requireEnv(String key) {
        String value = env(key);
        if (value == null) {
            throw OauthLoginFaults.oauthInvalid();
        }
        return value;
    }

    private String send(HttpRequest request) {
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            int status = response.statusCode();
            if (status < HTTP_OK || status >= HTTP_REDIRECT) {
                throw OauthLoginFaults.oauthInvalid();
            }
            return response.body();
        } catch (IOException ex) {
            throw wrap(ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw wrap(ex);
        }
    }

    private static RuntimeException wrap(Exception cause) {
        RuntimeException invalid = OauthLoginFaults.oauthInvalid();
        invalid.initCause(cause);
        return invalid;
    }
}
