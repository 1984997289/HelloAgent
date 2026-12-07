package com.cn.llm.plan_solve.model.interpret;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * @Author: meng.cao
 * @Date: 2026/12/6 17:43
 * @DESCRIPTION: 结构化目标
 * 定义Interpreter 与  Planner之前的契约桥梁
 */
@Data
public class GoalSpec {

    /**
     * 结构化目标 版本
     */
    public String schemaVersion;

    /**
     * 用户目标-原始问题
     */
    public String objectives;

    /**
     * 输入
     */
    public Map<String, Object> inputs;

    public List<OutputSpec> outputs;

    public List<ConstraintSpec> constraints;
}
