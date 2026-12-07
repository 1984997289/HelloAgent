package com.cn.llm.plan_solve.service;

import com.cn.llm.plan_solve.model.interpret.InterpretationResult;

/** 从用户请求提取结构化目标，必要时返回澄清问题。 */
public interface GoalInterpreter {
    InterpretationResult interpret(String userRequest);
}