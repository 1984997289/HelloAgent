package com.cn.server.model;

import lombok.Data;

import java.util.List;

/**
 * @Author: meng.cao
 * @Date: 2026/11/27 22:53
 * @DESCRIPTION:
 */
@Data
public class GenMcpToolInfo {

    // 工具名称
    public String name;
    // 工具描述
    public String desc;
    // 工具模式
    public String mode;
    // 下游 HTTP 请求方法
    public String action;
    // 是否为只读工具
    public Boolean readOnly;
    // 下游请求使用的 Cookie
    public String cookie;
    // 下游服务地址
    public String url;
    // 下游接口路径
    public String apiPath;
    // 工具参数名称
    public List<Parameter> parameters;
    // 提取下游响应的 JSON Pointer
    public String resultPointer;
    // 系统配置
    public String system;
    // 工具关联对象
    public List<String> objects;
    // 是否需要确认
    public Boolean requiresConfirmation;

    @Data
    public static class Parameter{
        String name;
        String type;
        Boolean required;
        String location;
    }
}
