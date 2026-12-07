package com.cn.llm.plan_solve.model.interpret;

import lombok.Data;

import java.util.List;

/**
 * @Author: meng.cao
 * @Date: 2026/12/6 17:49
 * @DESCRIPTION: 约束条件最小定义
 */
@Data
public class ConstraintSpec {

    /**
     * 	这条约束适用的输出 ID。可以引用一项或多项。
     */
    public List<String> appliesTo;
    /**
     * 	这些输出需要满足的条件的描述
     */
    public String description;
}
