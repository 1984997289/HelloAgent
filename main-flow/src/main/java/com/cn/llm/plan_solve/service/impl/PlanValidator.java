package com.cn.llm.plan_solve.service.impl;

import com.cn.llm.plan_solve.model.interpret.GoalSpec;
import com.cn.llm.plan_solve.model.interpret.OutputSpec;
import com.cn.llm.plan_solve.model.plan.PlanOutput;
import com.cn.llm.plan_solve.model.plan.PlanSpec;
import com.cn.llm.plan_solve.model.plan.PlanStep;
import com.cn.llm.plan_solve.model.plan.PlanValue;
import io.modelcontextprotocol.modern.McpSchema;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** 检查计划引用、能力参数和目标交付物的绑定。 */
final class PlanValidator {
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private PlanValidator() {
    }

    static void validate(PlanSpec plan, GoalSpec goal, Map<String, McpSchema.Tool> tools) {
        require(plan != null && "1".equals(plan.schemaVersion)
                && plan.steps != null && !plan.steps.isEmpty() && plan.outputs != null,
                "缺少步骤、交付绑定或版本不受支持");

        Map<String, McpSchema.Tool> previous = new LinkedHashMap<>();
        for (PlanStep step : plan.steps) {
            require(step != null && present(step.id) && !previous.containsKey(step.id),
                    "步骤标识缺失或重复");
            McpSchema.Tool tool = tools.get(step.capabilityId);
            require(tool != null && step.arguments != null, "步骤能力不存在或参数缺失：" + step.id);
            JsonNode schema = JSON.valueToTree(tool.inputSchema());
            for (JsonNode required : schema.path("required")) {
                require(step.arguments.containsKey(required.asText()),
                        "步骤 " + step.id + " 缺少必填参数 " + required.asText());
            }
            for (Map.Entry<String, PlanValue> argument : step.arguments.entrySet()) {
                JsonNode property = schema.path("properties").path(argument.getKey());
                require(!property.isMissingNode() || schema.path("additionalProperties").asBoolean(true),
                        "步骤 " + step.id + " 包含未声明参数 " + argument.getKey());
                validateArgument(argument.getValue(), goal, previous, property, step.id + "." + argument.getKey());
            }
            previous.put(step.id, tool);
        }

        Set<String> remaining = new HashSet<>();
        for (OutputSpec output : goal.outputs) {
            remaining.add(output.id);
        }
        for (PlanOutput output : plan.outputs) {
            require(output != null && remaining.remove(output.outputId), "交付标识不存在或重复");
            require(output.source != null && "stepOutput".equals(output.source.type),
                    "交付项必须引用步骤结果：" + output.outputId);
            resultSchema(output.source, previous);
        }
        require(remaining.isEmpty(), "缺少目标交付项：" + remaining);
    }

    private static void validateArgument(PlanValue value, GoalSpec goal, Map<String, McpSchema.Tool> previous,
                                         JsonNode property, String location) {
        require(value != null && present(value.type), "参数缺少来源类型：" + location);
        switch (value.type) {
            case "literal":
                require(value.key == null && value.stepId == null && value.field == null,
                        "字面量不能同时引用输入或步骤：" + location);
                validateType(JSON.valueToTree(value.value), property, location);
                break;
            case "goalInput":
                require(present(value.key) && goal.inputs.containsKey(value.key)
                                && value.stepId == null && value.field == null && value.value == null,
                        "目标输入引用无效：" + location);
                validateType(JSON.valueToTree(goal.inputs.get(value.key)), property, location);
                break;
            case "stepOutput":
                JsonNode sourceType = resultSchema(value, previous).path("type");
                JsonNode targetType = property.path("type");
                if (sourceType.isString() && targetType.isString()) {
                    require(sourceType.equals(targetType)
                                    || ("integer".equals(sourceType.asText()) && "number".equals(targetType.asText())),
                            "步骤结果类型与参数不兼容：" + location);
                }
                break;
            default:
                throw new IllegalStateException("计划校验失败，未知参数来源类型：" + value.type);
        }
    }

    private static JsonNode resultSchema(PlanValue value, Map<String, McpSchema.Tool> previous) {
        require(present(value.stepId) && value.key == null && value.value == null,
                "步骤结果引用格式无效");
        McpSchema.Tool source = previous.get(value.stepId);
        require(source != null, "步骤引用不存在或指向后续步骤：" + value.stepId);
        JsonNode schema = JSON.valueToTree(source.outputSchema());
        if (value.field == null) {
            return schema;
        }
        require(present(value.field), "步骤结果字段不能为空");
        JsonNode properties = schema.path("properties");
        // 工具未声明字段契约时，只能确认步骤存在，字段由执行阶段检查。
        require(!properties.isObject() || properties.has(value.field)
                        || schema.path("additionalProperties").asBoolean(true),
                "步骤未声明结果字段：" + value.stepId + "." + value.field);
        return properties.path(value.field);
    }

    private static void validateType(JsonNode value, JsonNode property, String location) {
        JsonNode type = property.path("type");
        if (!type.isString()) {
            return;
        }
        boolean matches;
        switch (type.asText()) {
            case "string": matches = value.isString(); break;
            case "integer": matches = value.isIntegralNumber(); break;
            case "number": matches = value.isNumber(); break;
            case "boolean": matches = value.isBoolean(); break;
            case "array": matches = value.isArray(); break;
            case "object": matches = value.isObject(); break;
            case "null": matches = value.isNull(); break;
            default: matches = true;
        }
        require(matches, "参数类型不符：" + location + "，要求 " + type.asText());
    }

    private static boolean present(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private static void require(boolean condition, String reason) {
        if (!condition) {
            throw new IllegalStateException("计划校验失败，" + reason);
        }
    }
}