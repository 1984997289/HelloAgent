package com.cn.llm.plan_solve.model.interpret;

/** 表示意图解释阶段的业务结果。 */
public sealed interface InterpretationResult permits NeedsClarification, Ready {
}