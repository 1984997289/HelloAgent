package com.cn.server.feature;

import io.modelcontextprotocol.modern.server.McpRequestContext;
import io.modelcontextprotocol.modern.server.feature.McpSyncTool;
import io.modelcontextprotocol.modern.server.feature.McpSyncToolRepository;
import io.modelcontextprotocol.modern.server.feature.ToolsPage;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class GenMcpToolRepository implements McpSyncToolRepository {

    private final Map<String, McpSyncTool> toolsByName = new LinkedHashMap<>();

    public GenMcpToolRepository(List<McpSyncTool> tools) {
        for (McpSyncTool tool : tools) {
            String name = tool.definition().name();
            if (toolsByName.putIfAbsent(name, tool) != null) {
                throw new IllegalArgumentException("MCP 工具名称重复 " + name);
            }
        }
    }

    @Override
    public ToolsPage list(McpRequestContext ctx, String cursor) {
        return ToolsPage.of(toolsByName.values().stream()
                .map(McpSyncTool::definition)
                .toList());
    }

    @Override
    public McpSyncTool find(McpRequestContext ctx, String name) {
        return toolsByName.get(name);
    }
}
