package com.mufeng.agenthub.infrastructure.util;

import com.alibaba.fastjson.JSON;
import okhttp3.*;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * OkHttp 网络请求工具类
 *
 * @author lith
 */
public class OkHttpUtils {
    // 全局唯一的 OkHttpClient 实例
    public static final OkHttpClient OK_HTTP_CLIENT;

    // JSON 媒体类型常量
    private static final MediaType JSON_MEDIA_TYPE = MediaType.parse("application/json; charset=utf-8");

    // 静态初始化块，只执行一次
    static {
        OK_HTTP_CLIENT = new OkHttpClient.Builder()
                // 连接超时
                .connectTimeout(15, TimeUnit.SECONDS)
                // 读取超时
                .readTimeout(15, TimeUnit.SECONDS)
                // 写入超时
                .writeTimeout(15, TimeUnit.SECONDS)
                .build();
    }

    // 私有化构造方法，禁止外部实例化
    private OkHttpUtils() {
    }

    /**
     * 发送 GET 请求
     *
     * @param url     请求地址
     * @param params  请求参数（键值对，可为 null）
     * @param headers 请求头（键值对，可为 null）
     * @return 响应结果字符串
     * @throws IOException 网络异常
     */
    public static String doGet(String url, Map<String, String> params, Map<String, String> headers) throws IOException {
        // 1. 拼接 GET 参数到 URL
        String finalUrl = buildUrlWithParams(url, params);

        // 2. 构建请求
        Request.Builder requestBuilder = new Request.Builder().url(finalUrl);

        // 3. 添加请求头
        addHeadersToRequest(requestBuilder, headers);

        // 4. 发送请求并获取响应
        Request request = requestBuilder.build();
        try (Response response = OK_HTTP_CLIENT.newCall(request).execute()) {
            // 检查响应是否成功
            if (!response.isSuccessful()) {
                throw new IOException("请求失败: " + response.code() + " " + response.message());
            }
            // 读取响应体（自动关闭）
            ResponseBody responseBody = response.body();
            return responseBody != null ? responseBody.string() : "";
        }
    }

    /**
     * 发送 POST 请求（JSON 格式）
     *
     * @param url     请求地址
     * @param param   JSON 格式的请求体字符串（不可为 null/空）
     * @param headers 请求头（键值对，可为 null，默认会添加 Content-Type: application/json）
     * @return 响应结果字符串
     * @throws IOException 网络异常
     */
    public static String doPostJson(String url, Object param, Map<String, String> headers) throws IOException {
        // 1. 校验 JSON 字符串
        if (param == null) {
            throw new IllegalArgumentException("JSON 请求体不能为空");
        }

        // 2. 构建 JSON 请求体
        RequestBody requestBody = RequestBody.create(JSON.toJSONString(param), JSON_MEDIA_TYPE);

        // 3. 构建请求
        Request.Builder requestBuilder = new Request.Builder()
                .url(url)
                .post(requestBody);

        // 4. 添加请求头（默认补充 Content-Type: application/json）
        Map<String, String> finalHeaders = new HashMap<>();
        if (headers != null) {
            finalHeaders.putAll(headers);
        }
        // 确保 Content-Type 是 JSON 格式（避免外部传入错误的 Content-Type）
        finalHeaders.putIfAbsent("Content-Type", "application/json; charset=utf-8");
        addHeadersToRequest(requestBuilder, finalHeaders);

        // 5. 发送请求并获取响应
        Request request = requestBuilder.build();
        try (Response response = OK_HTTP_CLIENT.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("请求失败: " + response.code() + " " + response.message());
            }
            ResponseBody responseBody = response.body();
            return responseBody != null ? responseBody.string() : "";
        }
    }

    /**
     * 发送 POST 请求（表单格式）
     *
     * @param url     请求地址
     * @param params  请求参数（键值对，可为 null）
     * @param headers 请求头（键值对，可为 null）
     * @return 响应结果字符串
     * @throws IOException 网络异常
     */
    public static String doPostForm(String url, Map<String, String> params, Map<String, String> headers) throws IOException {
        // 1. 构建 POST 表单参数
        FormBody.Builder formBuilder = new FormBody.Builder();
        if (params != null && !params.isEmpty()) {
            for (Map.Entry<String, String> entry : params.entrySet()) {
                formBuilder.add(entry.getKey(), entry.getValue());
            }
        }
        RequestBody requestBody = formBuilder.build();

        // 2. 构建请求
        Request.Builder requestBuilder = new Request.Builder()
                .url(url)
                .post(requestBody);

        // 3. 添加请求头
        addHeadersToRequest(requestBuilder, headers);

        // 4. 发送请求并获取响应
        Request request = requestBuilder.build();
        try (Response response = OK_HTTP_CLIENT.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("请求失败: " + response.code() + " " + response.message());
            }
            ResponseBody responseBody = response.body();
            return responseBody != null ? responseBody.string() : "";
        }
    }

    /**
     * 拼接 GET 请求的 URL 和参数
     */
    private static String buildUrlWithParams(String url, Map<String, String> params) {
        if (params == null || params.isEmpty()) {
            return url;
        }

        StringBuilder urlBuilder = new StringBuilder(url);
        // 判断 URL 是否已有参数分隔符
        if (url.contains("?")) {
            urlBuilder.append("&");
        } else {
            urlBuilder.append("?");
        }

        // 拼接参数
        for (Map.Entry<String, String> entry : params.entrySet()) {
            urlBuilder.append(entry.getKey())
                    .append("=")
                    .append(entry.getValue())
                    .append("&");
        }
        // 移除最后一个多余的 &
        urlBuilder.deleteCharAt(urlBuilder.length() - 1);
        return urlBuilder.toString();
    }

    /**
     * 给请求添加自定义头信息
     */
    private static void addHeadersToRequest(@NotNull Request.Builder requestBuilder, Map<String, String> headers) {
        if (headers != null && !headers.isEmpty()) {
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                requestBuilder.header(entry.getKey(), entry.getValue());
            }
        }
    }
}