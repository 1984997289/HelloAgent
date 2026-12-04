package com.cn.server.feature;

import io.modelcontextprotocol.modern.McpSchema.ReadResourceResult;
import io.modelcontextprotocol.modern.McpSchema.Resource;
import io.modelcontextprotocol.modern.McpSchema.TextResourceContents;
import io.modelcontextprotocol.modern.server.McpRequestContext;
import io.modelcontextprotocol.modern.server.McpSyncResponse;
import io.modelcontextprotocol.modern.server.feature.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * @Author: meng.cao
 * @Date: 2026/11/28 23:32
 * @DESCRIPTION:
 */
public class GenMcpResourceRepository implements McpSyncResourceRepository {
    private static final String URI = "guide://members/query";
    private static final String MIME_TYPE = "text/markdown";
    private static final String GUIDE_PATH = "/mcp-guides/member-query.md";
    private static final Resource GUIDE = Resource.builder(URI, "成员查询说明")
            .mimeType(MIME_TYPE)
            .description("我是任务管理系统成员接口资源描述")
            .build();

    private final McpSyncResource guide;

    public GenMcpResourceRepository() throws IOException {
        try (var input = GenMcpResourceRepository.class.getResourceAsStream(GUIDE_PATH)) {
            if (input == null) {
                throw new IOException("缺少 MCP 资源文件 " + GUIDE_PATH);
            }
            String content = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            McpSyncResource.Handler handler = (ctx, request) -> {
                TextResourceContents build = TextResourceContents.builder(URI, content)
                        .mimeType(MIME_TYPE)
                        .build();
                ReadResourceResult.Builder builder = ReadResourceResult.builder(List.of(build));
                return McpSyncResponse.result(
                        builder.build());
            };
            guide = McpSyncResource.of(handler);
        }
    }

    @Override
    public ResourcesPage list(McpRequestContext ctx, String cursor) {
        return ResourcesPage.of(List.of(GUIDE));
    }


    @Override
    public McpSyncResource find(McpRequestContext ctx, String uri) {
        return URI.equals(uri) ? guide : null;
    }

    @Override
    public ResourceTemplatesPage listTemplates(McpRequestContext ctx, String cursor) {
        return McpSyncResourceRepository.super.listTemplates(ctx, cursor);
    }
    @Override
    public McpSyncResourceTemplate findTemplate(McpRequestContext ctx, String uriTemplate) {
        return McpSyncResourceRepository.super.findTemplate(ctx, uriTemplate);
    }

    @Override
    public boolean supportsSubscribe() {
        return McpSyncResourceRepository.super.supportsSubscribe();
    }

    @Override
    public boolean supportsCompletion() {
        return McpSyncResourceRepository.super.supportsCompletion();
    }


}
