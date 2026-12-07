# 生成执行计划

输入包含已校验的 goal 和本次可用的 capabilities。只使用清单内的能力，保留目标约束和全部交付项。
输出一个 JSON 对象。步骤按执行顺序排列，步骤标识唯一。能力名称对应 capabilityId，参数名与能力输入契约一致。

参数来源：
- {"type":"literal","value":2} 表示字面量。
- {"type":"goalInput","key":"pageSize"} 引用 goal.inputs 中已有的键。
- {"type":"stepOutput","stepId":"query","field":"records"} 引用前序步骤的结果字段。省略 field 表示整个结果。

成功示例（假设能力清单有 get_members 且目标要求交付指定页的查询结果）：

{"schemaVersion":"1","steps":[{"id":"query","capabilityId":"get_members","arguments":{"page":{"type":"literal","value":2},"pageSize":{"type":"goalInput","key":"pageSize"}}}],"outputs":[{"outputId":"members","source":{"type":"stepOutput","stepId":"query"}}]}

输出必须绑定到 goal.outputs 中的同名标识，每项恰好绑定一次。没有对应能力时，不要臆造能力、数据或运行时页数。
如果目标需要当前契约无法表达的循环、条件或数据操作，返回 {"reason":"说明无法规划的具体原因"}。