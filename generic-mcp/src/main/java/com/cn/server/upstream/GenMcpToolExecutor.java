package com.cn.server.upstream;

/**
 * @Author: meng.cao
 * @Date: 2026/11/28 0:41
 * @DESCRIPTION:
 */
import com.cn.server.model.GenMcpToolInfo;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.StringJoiner;

@Slf4j
public class GenMcpToolExecutor {

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    public String execute(GenMcpToolInfo tool, Map<String, Object> arguments)
            throws IOException, InterruptedException {
        if (!"GET".equalsIgnoreCase(tool.getAction())) {
            throw new IllegalArgumentException("当前执行器仅支持 GET");
        }

        URI targetUri = buildUri(tool, arguments);
        HttpRequest.Builder targetBuilder = HttpRequest.newBuilder(targetUri)
                .timeout(Duration.ofSeconds(10))
                .header("Accept", "application/json")
                .GET();
        if (tool.getCookie() != null){
            targetBuilder.header("Cookie",tool.getCookie());
        }
        HttpRequest request = targetBuilder.build();

        HttpResponse<String> response = httpClient.send(
                request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("下游接口返回 HTTP " + response.statusCode());
        }

        String pointer = tool.getResultPointer();
        if (pointer == null || pointer.isEmpty()) {
            return response.body();
        }

        var result = jsonMapper.readTree(response.body()).at(pointer);
        if (result.isMissingNode()) {
            throw new IOException("下游响应缺少配置的结果节点");
        }
        log.info("已完成请求创建[{}]",request.toString());
        return result.toString();
    }

    private URI buildUri(GenMcpToolInfo tool, Map<String, Object> arguments) {
        String path = tool.getApiPath();
        StringJoiner query = new StringJoiner("&");

        for (GenMcpToolInfo.Parameter parameter : tool.getParameters()) {
            String name = parameter.getName();
            boolean pathParameter = "path".equals(parameter.getLocation());
            Object value = arguments.get(name);

            if (value == null) {
                if (pathParameter || Boolean.TRUE.equals(parameter.getRequired())) {
                    throw new IllegalArgumentException("缺少必填参数 " + name);
                }
                continue;
            }

            String text = scalarText(parameter, value);

            if (pathParameter) {
                if (text.isBlank() || ".".equals(text) || "..".equals(text)) {
                    throw new IllegalArgumentException("路径参数值无效 " + name);
                }

                String placeholder = "{" + name + "}";
                if (!path.contains(placeholder)) {
                    throw new IllegalArgumentException("路径缺少占位符 " + placeholder);
                }
                path = path.replace(placeholder, encode(text));
            } else if ("query".equals(parameter.getLocation())) {
                query.add(encode(name) + "=" + encode(text));
            } else {
                throw new IllegalArgumentException("不支持的参数位置 " + name);
            }
        }

        if (path.contains("{") || path.contains("}")) {
            throw new IllegalArgumentException("下游路径仍有未填充的占位符");
        }

        String baseUrl = tool.getUrl().replaceFirst("/+$", "");
        URI uri = URI.create(baseUrl + path
                + (query.length() == 0 ? "" : "?" + query));

        if (!("http".equalsIgnoreCase(uri.getScheme())
                || "https".equalsIgnoreCase(uri.getScheme())) || uri.getHost() == null) {
            throw new IllegalArgumentException("下游地址必须是完整的 HTTP 或 HTTPS URL");
        }
        log.info("执行[{}] [{}]工具，请求地址[{}]",tool.getName(),tool.getDesc(),uri);
        return uri;
    }


    /**
     * 校验参数类型 是否与工具定义一致
     * @param parameter 工具定义的参数&类型
     * @param value 参数值 -value
     * @return 是否一致:[true-一致]，[false-不一致]
     */
    private String scalarText(GenMcpToolInfo.Parameter parameter, Object value) {
        boolean correctType = switch (parameter.getType()) {
            case "string" -> value instanceof String;
            case "boolean" -> value instanceof Boolean;
            case "integer" -> value instanceof Integer || value instanceof Long
                    || value instanceof java.math.BigInteger
                    || value instanceof Byte || value instanceof Short;
            case "number" -> value instanceof Number;
            default -> false;
        };

        if (!correctType) {
            throw new IllegalArgumentException(
                    "参数 " + parameter.getName() + " 必须是 " + parameter.getType());
        }

        return value.toString();
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8)
                .replace("+", "%20");
    }
}