package com.cn.llm.plan_solve.model.interpret;

import lombok.Data;

/** 携带已通过契约校验、可交给 Planner 的目标。 */
@Data
public final class Ready implements InterpretationResult {
    private final GoalSpec goal;

    public Ready(GoalSpec goal) {
        this.goal = goal;
    }

    public GoalSpec getGoal() {
        return goal;
    }
}
