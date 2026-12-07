package com.cn.llm.plan_solve.model.interpret;

/** 接收模型返回的候选 JSON，字段由 Jackson 反序列化填充。 */
public final class Candidate {
    public String status;
    public GoalSpec goal;
    public String question;
}