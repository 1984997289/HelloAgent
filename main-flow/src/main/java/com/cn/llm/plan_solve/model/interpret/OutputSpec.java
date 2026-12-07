package com.cn.llm.plan_solve.model.interpret;

import lombok.Data;

/**
 * @Author: meng.cao
 * @Date: 2026/12/6 17:49
 * @DESCRIPTION: 输出最小定义
 */
@Data
public class OutputSpec {
    /**
     * 输出标识
     */
    public String id;
    /**
     * 输出描述
     */
    public String description;
}
