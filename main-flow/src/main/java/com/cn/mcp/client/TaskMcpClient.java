package com.cn.mcp.client;


import io.modelcontextprotocol.modern.McpSchema;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TaskMcpClient {

    private static final Logger log = LoggerFactory.getLogger(TaskMcpClient.class);
    public String taskMcpEndpoint ="http://127.0.0.1:8001/mcp";

    public McpSyncClient initial(){
        HttpClientMcpTransport transport = HttpClientMcpTransport.builder(taskMcpEndpoint).build();
        McpSyncClient client = McpClient
                .sync(transport)
                .clientInfo(McpSchema.Implementation.builder("my-client","0.0.1").build())
                .build();
        log.info("初始化完成 任务 mcp 客户端,{}",client);
        return client;
    }

    public static void main(String[] args) {
        McpSyncClient taskMcpClient = new TaskMcpClient().initial();
        McpSchema.ListToolsResult list = taskMcpClient.tools().list();
        System.out.println("查询到任务MCP有一下可用工具：");
        for (McpSchema.Tool tool : list.tools()) {
            System.out.println("工具名称：["+tool.name()+"],工具描述：["+tool.description()+"]");
        }
    }
}
