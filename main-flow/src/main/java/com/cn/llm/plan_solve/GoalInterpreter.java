package com.cn.llm.plan_solve;

import com.cn.llm.LLMClient;
import com.cn.llm.plan_solve.model.interpret.InterpretationResult;
import com.cn.llm.plan_solve.service.impl.GoalInterpreterImpl;
import tools.jackson.databind.json.JsonMapper;

import java.util.Scanner;

/** 从控制台运行独立的意图解释流程。 */
public final class GoalInterpreter {
    private GoalInterpreter() {
    }

    public static void main(String[] args) {
        String request = String.join(" ", args);
        if (request.codePoints().allMatch(Character::isWhitespace)) {
            System.out.print("请输入任务：");
            try (Scanner scanner = new Scanner(System.in)) {
                if (!scanner.hasNextLine()) {
                    return;
                }
                request = scanner.nextLine();
            }
        }

        LLMClient llm = LLMClient.initialLLMClient();
        GoalInterpreterImpl interpreter = new GoalInterpreterImpl(llm);
        InterpretationResult result = interpreter.interpret(request);
        System.out.println(JsonMapper.builder().build()
                .writerWithDefaultPrettyPrinter().writeValueAsString(result));
    }
}