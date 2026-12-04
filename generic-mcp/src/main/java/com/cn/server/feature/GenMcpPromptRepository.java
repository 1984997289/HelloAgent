package com.cn.server.feature;

import io.modelcontextprotocol.modern.server.McpRequestContext;
import io.modelcontextprotocol.modern.server.feature.McpSyncPrompt;
import io.modelcontextprotocol.modern.server.feature.McpSyncPromptRepository;
import io.modelcontextprotocol.modern.server.feature.PromptsPage;

/**
 * @Author: meng.cao
 * @Date: 2026/11/28 23:34
 * @DESCRIPTION:
 */
public class GenMcpPromptRepository implements McpSyncPromptRepository {
    @Override
    public PromptsPage list(McpRequestContext ctx, String cursor) {
        return null;
    }

    @Override
    public McpSyncPrompt find(McpRequestContext ctx, String name) {
        return null;
    }

    @Override
    public boolean supportsCompletion() {
        return McpSyncPromptRepository.super.supportsCompletion();
    }
}
