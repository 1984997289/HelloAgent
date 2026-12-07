package com.cn.llm.plan_solve.model.plan;

import java.util.Map;

/** 计划中的一次能力调用。 */
public class PlanStep {
    /** 步骤在本计划内的唯一标识，供其他步骤和交付物引用。 */
    public String id;

    /** 已注册能力的标识，可对应 MCP 工具或本地操作。 */
    public String capabilityId;

    /** 参数名到参数来源的映射，参数名以能力契约为准。 */
    public Map<String, PlanValue> arguments;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCapabilityId() {
        return capabilityId;
    }

    public void setCapabilityId(String capabilityId) {
        this.capabilityId = capabilityId;
    }

    public Map<String, PlanValue> getArguments() {
        return arguments;
    }

    public void setArguments(Map<String, PlanValue> arguments) {
        this.arguments = arguments;
    }

    @Override
    public String toString() {
        return "PlanStep{" + "id=" + id + ", " +
                "capabilityId=" + capabilityId + ", " +
                "arguments=" + arguments + "}";
    }
}
