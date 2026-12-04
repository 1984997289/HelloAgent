package com.cn;

import com.cn.server.feature.GenMcpResourceRepository;
import com.cn.server.feature.GenMcpToolRepository;
import com.cn.server.config.GenMcpConfigLoad;
import com.cn.server.config.GenMcpToolDefinition;
import com.cn.server.model.GenMcpGenericInfo;
import com.cn.server.upstream.GenMcpToolExecutor;
import io.modelcontextprotocol.modern.McpSchema;
import io.modelcontextprotocol.modern.server.McpServer;
import io.modelcontextprotocol.modern.server.feature.McpSyncTool;
import io.modelcontextprotocol.modern.server.feature.ResourcesFeature;
import io.modelcontextprotocol.modern.server.feature.ToolsFeature;
import io.modelcontextprotocol.modern.server.transport.HttpServletMcpTransport;
import lombok.extern.slf4j.Slf4j;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.startup.Tomcat;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

@Slf4j
public class GenericMcpServer {
    public static void main(String[] args) throws IOException, LifecycleException {
        GenMcpConfigLoad.loadedConfig config = new GenMcpConfigLoad().loadConfig();
        GenMcpGenericInfo serverInfo = config.genMcpGenericInfo();
        GenMcpGenericInfo.Http http = serverInfo.getHttp();
        String endpoint = serverInfo.getEndpoint();

        GenMcpToolDefinition toolFactory = new GenMcpToolDefinition(new GenMcpToolExecutor());
        List<McpSyncTool> tools = config.genMcpToolInfos().stream()
                .map(toolFactory::createTool)
                .toList();
        GenMcpToolRepository toolsRepository = new GenMcpToolRepository(tools);

        GenMcpResourceRepository resourceRepository = new GenMcpResourceRepository();
        McpServer server = McpServer.builder()
                .serverInfo(McpSchema.Implementation.builder(
                        serverInfo.getName(), serverInfo.getVersion()).build())
                .instructions("我是一个Steam HTTP的通用性MCP服务")
                .feature(ToolsFeature.ofSync(toolsRepository))
                .feature(ResourcesFeature.ofSync(resourceRepository))
                .build();

        HttpServletMcpTransport transport = HttpServletMcpTransport.builder(server)
                .endpoint(endpoint)
                .build();

        var baseDir = Files.createTempDirectory("generic-mcp-tomcat");
        var tomcat = new Tomcat();
        tomcat.setBaseDir(baseDir.toString());
        tomcat.setPort(http.getPort());
        var connector = tomcat.getConnector();
        connector.setProperty("address", http.getHost());

        var context = tomcat.addContext("", baseDir.toString());
        var servlet = Tomcat.addServlet(context, "mcp", transport);
        servlet.setAsyncSupported(true);
        context.addServletMappingDecoded(endpoint, "mcp");

        tomcat.start();
        log.info("MCP 服务已启动，监听地址={}，端口={}，入口={}，工具数={}",
                http.getHost(), connector.getLocalPort(), endpoint, tools.size());
        tomcat.getServer().await();
    }
}
