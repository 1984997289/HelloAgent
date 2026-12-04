package com.cn.server.config;

import com.cn.server.model.GenMcpGenericInfo;
import com.cn.server.model.GenMcpToolInfo;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * @Author: meng.cao
 * @Date: 2026/11/27 22:56
 * @DESCRIPTION: 加载 tools.json 配置文件读取配置信息
 */
@Slf4j
public class GenMcpConfigLoad {

    public record loadedConfig(GenMcpGenericInfo genMcpGenericInfo, List<GenMcpToolInfo> genMcpToolInfos){}

    public static final JsonMapper CONFIG_MAPPER = JsonMapper.builder()
            .propertyNamingStrategy(PropertyNamingStrategies.KEBAB_CASE)
            .build();
    public loadedConfig loadConfig(){
        InputStream inputStream = GenMcpConfigLoad.class.getResourceAsStream("/tools.json");
        if (Objects.isNull(inputStream )) {
            log.info("resources/tools.json 缺失");
            throw new IllegalStateException("resources/tools.json 缺失");
        }

        JsonNode mcpRoot = CONFIG_MAPPER.readTree(inputStream);

        JsonNode genericInfoNode = mcpRoot.get("mcp-root");
        GenMcpGenericInfo genericInfo = CONFIG_MAPPER.treeToValue(genericInfoNode, GenMcpGenericInfo.class);
        log.info("已读取 MCP 服务配置，名称={}，版本={}，入口={}",
                genericInfo.getName(), genericInfo.getVersion(), genericInfo.getEndpoint());

        JsonNode toolsNode = mcpRoot.path("content-definition").path("tools");
        if (!toolsNode.isArray()){
            log.info("tools.json 中的 content-definition.tools 必须是数组");
            throw new IllegalStateException("tools.json 中的 content-definition.tools 必须是数组");
        }

        List<GenMcpToolInfo> toolInfos = new ArrayList<>();
        for (JsonNode node : toolsNode) {
            if (!node.isObject()){
                log.info("content-definition.tools 的每一项必须是对象");
                throw new IllegalStateException("content-definition.tools 的每一项必须是对象");
            }
            toolInfos.add(CONFIG_MAPPER.treeToValue(node, GenMcpToolInfo.class));
        }
        log.info("已读取 {} 个 MCP 工具：{}", toolInfos.size(),
                toolInfos.stream().map(GenMcpToolInfo::getName).toList());

        loadedConfig loadedConfig = new loadedConfig(genericInfo, toolInfos);
//        log.info("完成配置信息读取 [{}] ",loadedConfig);
        return loadedConfig;
    }

    public static void main(String[] args) {
        GenMcpConfigLoad genMcpConfigLoad = new GenMcpConfigLoad();
        genMcpConfigLoad.loadConfig();
    }

}
