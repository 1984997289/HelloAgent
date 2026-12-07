package com.cn.llm.plan_solve.model.interpret;

import lombok.Data;

/** 携带需要用户确认的问题。 */
@Data
public final class NeedsClarification implements InterpretationResult {

    private final String question;

    public NeedsClarification(String question) {
        this.question = question;
    }

    public String getQuestion() {
        return question;
    }
}
