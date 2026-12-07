package com.cn.llm.plan_solve.model.plan;

/** 描述参数或交付物的取值方式，由计划校验器检查对应字段。 */
public class PlanValue {
    /**
     * 来源类型。literal 使用 value 中的字面量，goalInput 通过 key 读取目标输入，
     * stepOutput 通过 stepId 和可选的 field 读取步骤结果。
     */
    public String type;

    /** literal 对应的 JSON 值，保留数字、布尔、数组和对象等类型。 */
    public Object value;

    /** goalInput 对应的 GoalSpec.inputs 键名。 */
    public String key;

    /** stepOutput 引用的步骤标识。 */
    public String stepId;

    /** stepOutput 要读取的结果字段，省略时引用整个步骤结果。 */
    public String field;

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Object getValue() {
        return value;
    }

    public void setValue(Object value) {
        this.value = value;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getStepId() {
        return stepId;
    }

    public void setStepId(String stepId) {
        this.stepId = stepId;
    }

    public String getField() {
        return field;
    }

    public void setField(String field) {
        this.field = field;
    }

    @Override
    public String toString() {
        return "PlanValue{" + "type=" + type + ", " +
                "value=" + value + ", " +
                "key=" + key + ", " +
                "stepId=" + stepId + ", " +
                "field=" + field + "}";
    }
}
