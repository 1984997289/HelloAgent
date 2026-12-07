# HelloAgent
agent 学习

## Maven 模块

- `main-flow` 包含主入口、LLM 客户端、智能体流程以及应用资源。
- `generic-mcp` 提供独立的 MCP 服务。

使用 JDK 17，在项目根目录运行 `mvn test` 可构建两个模块。在 IntelliJ 中重新加载根 `pom.xml`，将运行配置的模块切换为 `main-flow`，主类仍为 `com.cn.Main`。