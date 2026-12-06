package com.cn.llm;

import com.cn.llm.LLMClient;
import io.modelcontextprotocol.modern.McpSchema;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public final class ReActAgent {
    private static final Pattern ACTION = Pattern.compile(
            "(?s)(?:Thought:[^\\r\\n]*\\R\\s*)?Action:[ \\t]*([\\w.-]+)\\[(.*)\\]");
    private static final JsonMapper JSON = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).build();
    private static final TypeReference<Map<String, Object>> ARGUMENTS = new TypeReference<>() {};

    private final LLMClient llm;
    private final McpSyncClient mcp;
    private final int maxSteps;

    public ReActAgent(LLMClient llm, McpSyncClient mcp, int maxSteps) {
        if (maxSteps < 1) {
            throw new IllegalArgumentException("maxSteps 必须为正数");
        }
        this.llm = llm;
        this.mcp = mcp;
        this.maxSteps = maxSteps;
    }

    public String run(String question) {
        var tools = new LinkedHashMap<String, McpSchema.Tool>();
        var page = mcp.tools().list();
        while (true) {
            for (var tool : page.tools()) tools.put(tool.name(), tool);
            if (page.nextCursor() == null) break;
            page = mcp.tools().cursor(page.nextCursor()).list();
        }

        String instructions;
        try (var stream = ReActAgent.class.getResourceAsStream("/prompt.md")) {
            if (stream == null) {
                throw new IllegalStateException("缺少类路径资源 /prompt.md");
            }
            instructions = new String(stream.readAllBytes(), StandardCharsets.UTF_8)
                    .replace("{tools}", JSON.writeValueAsString(tools.values()));
        } catch (IOException e) {
            throw new IllegalStateException("读取 ReAct 提示词失败", e);
        }
        List<LLMClient.Message> history = new ArrayList<LLMClient.Message>();
        System.out.println("我是智能助手的系统提示词："+instructions);
        history.add(new LLMClient.Message("system", instructions));
        history.add(new LLMClient.Message("user", question));
        for (int step = 0; step < maxSteps; step++) {
            String reply = llm.think(history, 0.0, ignored -> {}).strip();
            System.out.printf("%n[ReAct %d/%d] 模型回复%n%s%n", step + 1, maxSteps, reply);
            history.add(new LLMClient.Message("assistant", reply));
            var action = ACTION.matcher(reply);
            String observation;
            if (!action.matches()) {
                observation = "格式错误，请严格按指定格式输出一个 Action。";
            } else {
                String name = action.group(1);
                String input = action.group(2).strip();
                if (name.equals("Finish") && !input.isEmpty()) return input;
                System.out.printf("[ReAct %d/%d] Action: %s[%s]%n", step + 1, maxSteps, name, input);
                observation = tools.containsKey(name)
                        ? invoke(name, input) : "动作无效，请选择可用工具或提供完整的 Finish 答复。";
            }
            System.out.printf("[ReAct %d/%d] Observation: %s%n", step + 1, maxSteps, observation);
            history.add(new LLMClient.Message("user", "Observation: " + observation));
        }
        throw new IllegalStateException("已达到 " + maxSteps + " 轮，模型仍未给出最终答复");
    }

    private String invoke(String name, String input) {
        Map<String, Object> arguments;
        try {
            arguments = JSON.readValue(input, ARGUMENTS);
        } catch (JacksonException e) {
            return "参数格式错误，请传入一个 JSON 对象。";
        }
        if (arguments == null) return "工具参数必须是 JSON 对象。";
        McpSchema.CallToolResult call = mcp.tool(name).arguments(arguments).call();
        System.out.println("Call:"+call.meta());
        return JSON.writeValueAsString(call);
    }
}
