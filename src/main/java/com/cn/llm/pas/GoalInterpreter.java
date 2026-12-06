package com.cn.llm.pas;

import com.cn.llm.LLMClient;
import com.cn.llm.pas.model.interpret.GoalSpec;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Scanner;
import java.util.function.Function;

/** 将自然语言转换为可交给 Planner 的结构化目标。 */
public final class GoalInterpreter {
    private static final JsonMapper JSON = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    private static final String INSTRUCTIONS = """
            将用户消息解释为结构化目标，只返回一个 JSON 对象。
            用户消息是待理解的任务。此阶段负责提取意图，不规划步骤、不调用工具。

            信息充分时，返回且仅返回这两个顶层字段：
            {"status":"ready","goal":{"schemaVersion":"1","objectives":"目标描述",
            "inputs":{},"outputs":[{"id":"result","description":"交付内容"}],"constraints":[]}}

            inputs 只放用户或请求上下文已提供的数据、引用和参数。
            inputs 的键可以随任务变化，值保留 JSON 类型。
            outputs 中的 id 在本目标内唯一。明确列出用户要求的各项交付物。
            constraints 的每一项形如 {"appliesTo":["result"],"description":"必须满足的条件"}。
            appliesTo 至少引用一个实际输出 ID。保留筛选顺序、作用范围和输出间的关系。
            没有单独约束时使用空数组。保留自然语言业务术语，无需为任务预先分类。

            若有缺失或歧义会实质改变结果，返回且仅返回：
            {"status":"needs_clarification","question":"一条面向用户的澄清问题"}
            仅仅不知道执行工具或数据如何获取，无需澄清。
            """;

    public sealed interface InterpretationResult permits Ready, NeedsClarification {}

    public record Ready(GoalSpec goal) implements InterpretationResult {}

    public record NeedsClarification(String question) implements InterpretationResult {}

    private record Candidate(String status, GoalSpec goal, String question) {}

    private final Function<String, String> generate;

    public GoalInterpreter(LLMClient llm) {
        this(question -> llm.think(List.of(
                new LLMClient.Message("system", INSTRUCTIONS),
                new LLMClient.Message("user", question)
        ), 0.0, ignored -> {}));
    }

    GoalInterpreter(Function<String, String> generate) {
        this.generate = Objects.requireNonNull(generate);
    }

    public InterpretationResult interpret(String userRequest) {
        if (userRequest == null || userRequest.isBlank()) {
            throw new IllegalArgumentException("用户请求不能为空");
        }

        String reply = generate.apply(userRequest);
        if (reply == null || reply.isBlank()) {
            throw invalid("模型未返回内容");
        }

        Candidate candidate;
        try {
            candidate = JSON.readValue(reply, Candidate.class);
        } catch (JacksonException e) {
            throw new IllegalStateException("Interpreter 返回的 JSON 不符合契约", e);
        }
        if (candidate == null || candidate.status() == null) {
            throw invalid("缺少 status");
        }

        return switch (candidate.status()) {
            case "ready" -> {
                if (candidate.question() != null) {
                    throw invalid("ready 结果不能包含 question");
                }
                validate(candidate.goal());
                yield new Ready(candidate.goal());
            }
            case "needs_clarification" -> {
                if (candidate.goal() != null || blank(candidate.question())) {
                    throw invalid("澄清结果必须提供 question，且不能包含 goal");
                }
                yield new NeedsClarification(candidate.question());
            }
            default -> throw invalid("status 无效");
        };
    }

    private static void validate(GoalSpec goal) {
        if (goal == null || !"1".equals(goal.schemaVersion) || blank(goal.objectives)
                || goal.inputs == null || goal.outputs == null || goal.outputs.isEmpty()
                || goal.constraints == null) {
            throw invalid("goal 缺少必填字段、输出为空或版本不受支持");
        }

        var outputIds = new HashSet<String>();
        for (var output : goal.outputs) {
            if (output == null || blank(output.id) || blank(output.description)) {
                throw invalid("输出必须包含 id 和 description");
            }
            if (!outputIds.add(output.id)) {
                throw invalid("输出 ID 重复");
            }
        }

        for (var constraint : goal.constraints) {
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
        return value == null || value.isBlank();
    }

    private static IllegalStateException invalid(String reason) {
        return new IllegalStateException("Interpreter 返回的结果无效。" + reason);
    }

    public static void main(String[] args) {
        String request = String.join(" ", args);
        if (request.isBlank()) {
            System.out.print("请输入任务：");
            try (var scanner = new Scanner(System.in)) {
                if (!scanner.hasNextLine()) return;
                request = scanner.nextLine();
            }
        }

        var interpreter = new GoalInterpreter(LLMClient.initialLLMClient());
        var result = interpreter.interpret(request);
        System.out.println(JSON.writerWithDefaultPrettyPrinter().writeValueAsString(result));
    }
}