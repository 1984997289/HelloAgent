package com.cn.llm.plan_solve.model.plan;

import java.util.List;

/** 描述可交给执行器的步骤及交付物绑定。 */
public class PlanSpec {
    /** 计划契约版本，用于选择对应的解析和校验规则。 */
    public String schemaVersion;

    /** 按执行顺序排列的步骤，步骤参数只能引用前序步骤的结果。 */
    public List<PlanStep> steps;

    /** 将目标声明的各项交付物绑定到计划步骤的结果。 */
    public List<PlanOutput> outputs;

    public String getSchemaVersion() {
        return schemaVersion;
    }

    public void setSchemaVersion(String schemaVersion) {
        this.schemaVersion = schemaVersion;
    }

    public List<PlanStep> getSteps() {
        return steps;
    }

    public void setSteps(List<PlanStep> steps) {
        this.steps = steps;
    }

    public List<PlanOutput> getOutputs() {
        return outputs;
    }

    public void setOutputs(List<PlanOutput> outputs) {
        this.outputs = outputs;
    }

    @Override
    public String toString() {
        return "PlanSpec{" + "schemaVersion=" + schemaVersion + ", " +
                "steps=" + steps + ", " +
                "outputs=" + outputs + "}";
    }
}
