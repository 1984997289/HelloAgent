package com.cn.server.tool;

import com.cn.server.config.GenMcpToolDefinition;
import com.cn.server.model.GenMcpToolInfo;
import com.cn.server.upstream.GenMcpToolExecutor;
import io.modelcontextprotocol.modern.McpSchema;
import io.modelcontextprotocol.modern.server.McpSyncResponse;
import io.modelcontextprotocol.modern.server.feature.McpSyncTool;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;

/**
 * @Author: meng.cao
 * @Date: 2026/11/28 23:38
 * @DESCRIPTION:
 */
@Slf4j
public class GenMcpTool {

    public GenMcpToolDefinition toolDefinition;

    public GenMcpToolExecutor toolExecutor;

    public GenMcpTool(GenMcpToolDefinition toolDefinition, GenMcpToolExecutor toolExecutor){
        this.toolDefinition = toolDefinition;
        this.toolExecutor = toolExecutor;
    }

    public McpSyncTool createTool(GenMcpToolInfo info) {
        McpSchema.Tool tool = toolDefinition.generateTool(info);
        McpSyncTool.Handler handler = (ctx, request) -> {
            String result = null;
            try {
                result = toolExecutor.execute(info, request.arguments());
            } catch (IOException e) {
                throw new RuntimeException(e);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            var toolResult = McpSchema.CallToolResult.builder()
                    .addContent(McpSchema.TextContent.builder(result).build())
                    .build();
            return McpSyncResponse.result(toolResult);
        };
        McpSyncTool mcpSyncTool = McpSyncTool.of(tool, handler);
        log.info("已完成工具创建[{}]",mcpSyncTool.toString());
        return mcpSyncTool;
    }

}
