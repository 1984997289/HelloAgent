package com.cn.llm.plan_solve;

import com.cn.llm.LLMClient;
import com.cn.llm.plan_solve.model.interpret.InterpretationResult;
import com.cn.llm.plan_solve.model.interpret.NeedsClarification;
import com.cn.llm.plan_solve.model.interpret.Ready;
import com.cn.llm.plan_solve.model.plan.PlanSpec;
import com.cn.llm.plan_solve.service.Planner;
import com.cn.llm.plan_solve.service.impl.GoalInterpreterImpl;
import com.cn.llm.plan_solve.service.impl.PlannerImpl;
import com.cn.mcp.client.TaskMcpClient;
import tools.jackson.databind.json.JsonMapper;

/** 根据命令行提供的任务生成并显示计划。 */
public final class PlannerDemo {
    private PlannerDemo() {
    }

    public static void main(String[] args) {
        String request = String.join(" ", "每页10条先筛启用成员再取首位");
        if (request.trim().isEmpty()) {
            System.out.println("请在程序参数中提供自然语言任务。");
            return;
        }
        LLMClient llm = LLMClient.initialLLMClient();
        InterpretationResult result = new GoalInterpreterImpl(llm).interpret(request);
        if (result instanceof NeedsClarification) {
            System.out.println(((NeedsClarification) result).getQuestion());
            return;
        }
        Planner planner = new PlannerImpl(llm, new TaskMcpClient().initial());
        PlanSpec plan = planner.accessGoalSpec((Ready) result);
        System.out.println(JsonMapper.builder().build().writerWithDefaultPrettyPrinter().writeValueAsString(plan));
    }
}