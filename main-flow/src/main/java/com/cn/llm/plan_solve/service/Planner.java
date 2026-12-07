package com.cn.llm.plan_solve.service;

import com.cn.llm.plan_solve.model.interpret.Ready;
import com.cn.llm.plan_solve.model.plan.PlanSpec;

/** 将解释阶段确认的目标转换为经过校验的执行计划。 */
public interface Planner {
    PlanSpec accessGoalSpec(Ready ready);
}