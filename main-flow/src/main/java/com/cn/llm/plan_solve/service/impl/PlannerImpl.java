package com.cn.llm.plan_solve.service.impl;

import com.cn.llm.LLMClient;
import com.cn.llm.plan_solve.model.interpret.GoalSpec;
import com.cn.llm.plan_solve.model.interpret.Ready;
import com.cn.llm.plan_solve.model.plan.PlanSpec;
import com.cn.llm.plan_solve.service.Planner;
import io.modelcontextprotocol.modern.McpSchema;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/** 根据发现的 MCP 能力规划任务，业务调用由执行阶段完成。 */
public class PlannerImpl implements Planner {
    private static final JsonMapper JSON = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    private final Supplier<List<McpSchema.Tool>> discover;
    private final Function<String, String> generate;

    public PlannerImpl(LLMClient llm, McpSyncClient mcp) {
        String instructions = loadInstructions();
        this.discover = () -> discoverTools(mcp);
        this.generate = request -> llm.think(Arrays.asList(
                new LLMClient.Message("prompt", instructions),
                new LLMClient.Message("request", request)), 0.0, ignored -> {});
    }

    PlannerImpl(Supplier<List<McpSchema.Tool>> discover, Function<String, String> generate) {
        this.discover = discover;
        this.generate = generate;
    }

    @Override
    public PlanSpec accessGoalSpec(Ready ready) {
        GoalSpec goal = ready == null ? null : ready.getGoal();
        if (goal == null || goal.inputs == null || goal.outputs == null || goal.outputs.isEmpty()) {
            throw new IllegalArgumentException("规划需要已通过解释阶段校验的目标");
        }

        Map<String, McpSchema.Tool> tools = new LinkedHashMap<>();
        for (McpSchema.Tool tool : discover.get()) {
            if (tools.putIfAbsent(tool.name(), tool) != null) {
                throw new IllegalStateException("能力名称重复：" + tool.name());
            }
        }
        if (tools.isEmpty()) {
            throw new IllegalStateException("无法生成计划，当前没有可用能力");
        }

        Map<String, Object> request = new LinkedHashMap<>();
        request.put("goal", goal);
        request.put("capabilities", tools.values());

        PlanSpec plan;
        try {
            JsonNode candidate = JSON.readTree(generate.apply(JSON.writeValueAsString(request)));
            if (candidate == null || !candidate.isObject()) {
                throw new IllegalStateException("Planner 必须返回一个 JSON 对象");
            }
            if (candidate.size() == 1 && candidate.path("reason").isString()
                    && !candidate.path("reason").asText().trim().isEmpty()) {
                throw new IllegalStateException("无法生成计划：" + candidate.path("reason").asText());
            }
            plan = JSON.treeToValue(candidate, PlanSpec.class);
        } catch (JacksonException e) {
            throw new IllegalStateException("Planner 返回的 JSON 不符合契约", e);
        }

        PlanValidator.validate(plan, goal, tools);
        return plan;
    }

    private static List<McpSchema.Tool> discoverTools(McpSyncClient mcp) {
        McpSchema.ListToolsResult page = mcp.tools().list();
        List<McpSchema.Tool> tools = new java.util.ArrayList<>(page.tools());
        Set<String> cursors = new HashSet<>();
        while (page.nextCursor() != null) {
            if (!cursors.add(page.nextCursor())) {
                throw new IllegalStateException("MCP 工具列表返回重复的分页游标");
            }
            page = mcp.tools().cursor(page.nextCursor()).list();
            tools.addAll(page.tools());
        }
        return tools;
    }

    private static String loadInstructions() {
        InputStream resource = PlannerImpl.class.getResourceAsStream("/planner.md");
        if (resource == null) {
            throw new IllegalStateException("缺少类路径资源 /planner.md");
        }
        try (Scanner scanner = new Scanner(resource, StandardCharsets.UTF_8.name())) {
            scanner.useDelimiter("\\A");
            String instructions = scanner.hasNext() ? scanner.next() : "";
            if (scanner.ioException() != null) {
                throw new java.io.UncheckedIOException("读取规划提示词失败", scanner.ioException());
            }
            return instructions;
        }
    }
}