package com.cn.server.transport;

import io.modelcontextprotocol.modern.server.McpServer;
import io.modelcontextprotocol.modern.server.transport.HttpServletMcpTransport;

/**
 * @Author: meng.cao
 * @Date: 2026/11/28 23:15
 * @DESCRIPTION:
 */
public class GenMcpTransports {

    public HttpServletMcpTransport transport(McpServer server){
        return HttpServletMcpTransport.builder(server)
                .endpoint( "/mcp")
                .build();
    }
}
