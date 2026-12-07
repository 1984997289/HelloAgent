package com.cn.llm.plan_solve.model.plan;

/** 将一项用户要求的交付物关联到执行结果。 */
public class PlanOutput {
    /** 对应 GoalSpec.outputs 中的一项输出标识。 */
    public String outputId;

    /** 交付物来源，要求使用 stepOutput 引用。 */
    public PlanValue source;

    public String getOutputId() {
        return outputId;
    }

    public void setOutputId(String outputId) {
        this.outputId = outputId;
    }

    public PlanValue getSource() {
        return source;
    }

    public void setSource(PlanValue source) {
        this.source = source;
    }

    @Override
    public String toString() {
        return "PlanOutput{" + "outputId=" + outputId + ", " +
                "source=" + source + "}";
    }
}
