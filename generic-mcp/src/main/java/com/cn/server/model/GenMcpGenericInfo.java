package com.cn.server.model;

import lombok.Data;
import lombok.ToString;

/**
 * @Author: meng.cao
 * @Date: 2026/11/27 22:31
 * @DESCRIPTION:
 */
@Data
public class GenMcpGenericInfo {

    //MCP server 名称
    public String name;
    //MCP server 描述
    public String desc;
    //MCP server 版本
    public String version;
    //MCP server endpoint
    public String endpoint;
    //MCP server 部署信息
    public Http  http;

    @Data
    public static class Http{
        public String host;
        public Integer port;

        @ToString.Exclude
        public String authKey;
    }

}
