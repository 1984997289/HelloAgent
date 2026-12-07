package com.cn.llm.plan_solve.service.impl;

import com.cn.llm.LLMClient;
import com.cn.llm.plan_solve.model.interpret.Candidate;
import com.cn.llm.plan_solve.model.interpret.ConstraintSpec;
import com.cn.llm.plan_solve.model.interpret.GoalSpec;
import com.cn.llm.plan_solve.model.interpret.InterpretationResult;
import com.cn.llm.plan_solve.model.interpret.NeedsClarification;
import com.cn.llm.plan_solve.model.interpret.OutputSpec;
import com.cn.llm.plan_solve.model.interpret.Ready;
import com.cn.llm.plan_solve.service.GoalInterpreter;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/** 将自然语言转换为可交给 Planner 的结构化目标。 */
public final class GoalInterpreterImpl implements GoalInterpreter {
    private static final JsonMapper JSON = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();



    private final Function<String, String> generate;

    public GoalInterpreterImpl(LLMClient llm) {
        String prompt = loadInstructions();
        generate = (question -> {
            List<LLMClient.Message> messages = Arrays.asList(
                    new LLMClient.Message("prompt", prompt),
                    new LLMClient.Message("request", question)
            );
            return llm.think(messages, 0.0, ignored -> {});
        });
    }

    GoalInterpreterImpl(Function<String, String> generate) {
        this.generate = Objects.requireNonNull(generate);
    }

    @Override
    public InterpretationResult interpret(String userRequest) {
        if (blank(userRequest)) {
            throw new IllegalArgumentException("用户请求不能为空");
        }

            String reply = generate.apply(userRequest);
        if (blank(reply)) {
            throw invalid("模型未返回内容");
        }

        Candidate candidate;
        try {
            candidate = JSON.readValue(reply, Candidate.class);
        } catch (JacksonException e) {
            throw new IllegalStateException("Interpreter 返回的 JSON 不符合契约", e);
        }
        if (candidate == null || candidate.status == null) {
            throw invalid("缺少 status");
        }

        // 澄清表示用户需要补充信息，候选数据不合规属于模型输出错误。
        switch (candidate.status) {
            case "ready":
                if (candidate.question != null) {
                    throw invalid("ready 结果不能包含 question");
                }
                validate(candidate.goal);
                return new Ready(candidate.goal);
            case "needs_clarification":
                if (candidate.goal != null || blank(candidate.question)) {
                    throw invalid("澄清结果必须提供 question，且不能包含 goal");
                }
                return new NeedsClarification(candidate.question);
            default:
                throw invalid("status 无效");
        }
    }


    private static String loadInstructions() {
        InputStream inputStream =
                GoalInterpreterImpl.class.getResourceAsStream("/interpreter.md");

        if (inputStream == null) {
            throw new IllegalStateException("缺少类路径资源 /interpreter.md");
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            StringBuilder instructions = new StringBuilder();
            char[] buffer = new char[4096];
            int length;

            // 只追加本次读到的字符，保留 Markdown 原有的换行。
            while ((length = reader.read(buffer)) != -1) {
                instructions.append(buffer, 0, length);
            }

            return instructions.toString();
        } catch (IOException e) {
            throw new UncheckedIOException("读取意图解释提示词失败", e);
        }
    }

    private static void validate(GoalSpec goal) {
        if (goal == null || !"1".equals(goal.schemaVersion) || blank(goal.objectives)
                || goal.inputs == null || goal.outputs == null || goal.outputs.isEmpty()
                || goal.constraints == null) {
            throw invalid("goal 缺少必填字段、输出为空或版本不受支持");
        }

        Set<String> outputIds = new HashSet<>();
        for (OutputSpec output : goal.outputs) {
            if (output == null || blank(output.id) || blank(output.description)) {
                throw invalid("输出必须包含 id 和 description");
            }
            if (!outputIds.add(output.id)) {
                throw invalid("输出 ID 重复");
            }
        }

        for (ConstraintSpec constraint : goal.constraints) {
            if (constraint == null || blank(constraint.description)
                    || constraint.appliesTo == null || constraint.appliesTo.isEmpty()) {
                throw invalid("约束必须包含描述和至少一个输出 ID");
            }
            if (!outputIds.containsAll(constraint.appliesTo)) {
                throw invalid("约束引用了不存在的输出 ID");
            }
        }
    }

    private static boolean blank(String value) {
        return value == null || value.codePoints().allMatch(Character::isWhitespace);
    }

    private static IllegalStateException invalid(String reason) {
        return new IllegalStateException("Interpreter 返回的结果无效。" + reason);
    }
}
