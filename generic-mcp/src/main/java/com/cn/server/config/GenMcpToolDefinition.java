package com.cn.server.config;

import com.cn.server.upstream.GenMcpToolExecutor;
import com.cn.server.model.GenMcpToolInfo;
import io.modelcontextprotocol.modern.server.McpSyncResponse;
import io.modelcontextprotocol.modern.server.feature.McpSyncTool;
import io.modelcontextprotocol.modern.McpSchema;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @Author: meng.cao
 * @Date: 2026/11/27 23:51
 * @DESCRIPTION: 把从配置文件中加载的工具清单转化为 MCP-SDK 可读取 可执行的工具清单
 */
@Slf4j
public class GenMcpToolDefinition {

    private final GenMcpToolExecutor genMcpToolExecutor;

    public GenMcpToolDefinition(GenMcpToolExecutor genMcpToolExecutor) {
        this.genMcpToolExecutor = genMcpToolExecutor;
    }

    public McpSchema.Tool generateTool(GenMcpToolInfo toolInfo){
        Map<String, Object> properties = new LinkedHashMap<>();
        List<String> requiredParam = new ArrayList<>();

        List<GenMcpToolInfo.Parameter> parameters = toolInfo.getParameters();
        if (!parameters.isEmpty()){
            for (GenMcpToolInfo.Parameter parameter : parameters) {
                String name = parameter.getName();
                properties.put(name,Map.of("type",parameter.getType()));

                Boolean required = parameter.getRequired();
                if (required){
                    requiredParam.add(name);
                }
            }
        }

        Map<String, Object> inputSchema = new LinkedHashMap<>();
        inputSchema.put("type","object");
        inputSchema.put("properties",properties);
        if (!requiredParam.isEmpty()){
            inputSchema.put("required",requiredParam);
        }

        McpSchema.Tool build = McpSchema.Tool.builder(toolInfo.getName(), inputSchema)
                .description(toolInfo.getDesc())
                .build();
        log.info("已完成工具schema定义[{}]",build);
        return build;

    }
    public McpSyncTool createTool(GenMcpToolInfo info) {
        McpSchema.Tool tool = generateTool(info);
        McpSyncTool.Handler handler = (ctx, request) -> {
            String result = null;
            try {
                result = genMcpToolExecutor.execute(info, request.arguments());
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

    public static void main(String[] args) {
        GenMcpConfigLoad genMcpConfigLoad = new GenMcpConfigLoad();
        GenMcpConfigLoad.loadedConfig loadedConfig = genMcpConfigLoad.loadConfig();
        List<GenMcpToolInfo> genMcpToolInfos = loadedConfig.genMcpToolInfos();
        GenMcpToolDefinition genMcpToolDefinition = new GenMcpToolDefinition(new GenMcpToolExecutor());
        for (GenMcpToolInfo genMcpToolInfo : genMcpToolInfos) {
            McpSyncTool mcpSyncTool = genMcpToolDefinition.createTool(genMcpToolInfo);
        }
    }
}
