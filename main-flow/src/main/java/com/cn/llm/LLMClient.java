// Java 包名，对应源码目录 com/cn/llm。
package com.cn.llm;
// OpenAI SDK 客户端接口，字段依赖接口，构造时再选择具体的 HTTP 实现。
import com.openai.client.OpenAIClient;
// 基于 OkHttp 的实现，负责把 SDK 请求通过 HTTP 发出去。
import com.openai.client.okhttp.OpenAIOkHttpClient;
// 流式 HTTP 响应的包装类型，支持在读取完成后关闭资源。
import com.openai.core.http.StreamResponse;
// 聊天补全流中的一批增量更新，其中可能包含新增的文本。
import com.openai.models.chat.completions.ChatCompletionChunk;
// SDK 的请求参数类型，承载模型名、采样配置和消息列表。
import com.openai.models.chat.completions.ChatCompletionCreateParams;


// SLF4J 日志接口。实际输出由运行时加载的日志实现决定。
import org.slf4j.Logger;
// 按类名创建日志记录器。
import org.slf4j.LoggerFactory;
// YAML 加载选项，这里使用库的默认设置。
import org.yaml.snakeyaml.LoaderOptions;
// SnakeYAML 的解析入口。
import org.yaml.snakeyaml.Yaml;
// 将 YAML 解析为 Map、List、字符串等常用类型。
import org.yaml.snakeyaml.constructor.SafeConstructor;

// 读取或关闭输入流时可能出现的受检异常。
import java.io.IOException;
// 类路径资源以字节输入流的形式打开。
import java.io.InputStream;
// 保留 I/O 异常原因，同时让初始化方法无需声明 throws IOException。
import java.io.UncheckedIOException;
// 显式表示时间长度，避免仅用一个数字时混淆单位。
import java.time.Duration;
// 消息按顺序发送，使用 List 保留调用方给出的顺序。
import java.util.List;
// YAML 的键值映射由 Map 承载。
import java.util.Map;
// 表示接收一个文本片段且无返回值的回调。
import java.util.function.Consumer;

// 应用层的模型调用封装。final 禁止继承，调用方通过公开方法发起请求。
public final class LLMClient {
    // 所有 LLMClient 实例共用一个日志记录器，日志类别是当前类名。
    private static final Logger log = LoggerFactory.getLogger(LLMClient.class);


//    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(HelloAgentsLLM.class);

    // 项目内部的消息格式。record 自动生成构造器及 role()、content() 访问器。
    public record Message(String role, String content) {
    }

    // 保存模型 ID。每次构建请求时把它填入请求体。
    private final String model;
    // 保存 SDK 客户端，后续请求复用构造时设置的认证、地址和超时。
    private final OpenAIClient client;

    // 接受显式配置，调用方也可以直接构造客户端，例如在测试中传入本地服务地址。
    public LLMClient(
            String model, String apiKey, String baseUrl, Duration timeout) {
        // 模型属于请求参数，因此单独保存，实际值由调用方提供。
        this.model = model;
        // Builder 逐项收集 HTTP 客户端配置，build() 创建可复用的客户端。
        this.client = OpenAIOkHttpClient.builder()
                // 设置请求认证所用的密钥。
                .apiKey(apiKey)
                // 设置 API 根地址，SDK 在其基础上发出聊天补全请求。
                .baseUrl(baseUrl)
                // 将调用方提供的请求超时传给 SDK。
                .timeout(timeout)
                // 完成构建。模型请求会在 think() 中发起。
                .build();
    }

    // 工厂方法。Main 通过它从类路径读取配置，并转交给构造器。
    public static LLMClient initialLLMClient() {
        // 在 try 外声明根映射，解析成功后还要在 try 之后访问它。
        Map<?, ?> root;
        // 开头的 / 指向类路径根目录。try-with-resources 会在离开代码块时关闭流。
        try (InputStream config = LLMClient.class.getResourceAsStream("/application.yaml")) {
            // 找不到资源时 getResourceAsStream 返回 null，立即报告缺失的文件。
            if (config == null) {
                // 初始化所需的资源缺失，终止启动并指出具体资源路径。
                throw new IllegalStateException("Missing classpath resource: /application.yaml");
            }
            // 使用默认加载选项和安全构造器，按标准 YAML 类型解析配置。
            Yaml yaml = new Yaml(new SafeConstructor(new LoaderOptions()));
            // 读取整个 YAML 文档并得到顶层映射，后续按键取值。
            root = yaml.load(config);
        // 把受检 I/O 异常转换为运行时异常，并保留原始原因。
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read /application.yaml", e);
        }
        // 取顶层 llm 节点。这里假定节点存在且是映射，当前代码没有做结构校验。
        Map<?,?> llm = (Map<?,?>)root.get("llm");
        // model-id 对应请求中发送的 model 字段。
        String modelId =(String) llm.get("model-id");
        // api-key 用于 SDK 认证。这里只读取配置值。
        String apiKey =(String) llm.get("api-key");
        // base-url 指定请求发往哪一个 API 服务。
        String baseUrl =(String) llm.get("base-url");
        // 只有 timeout 键缺失时才用 60 秒。提供该键时，当前代码要求它能转换为 Integer。
        Integer timeout = llm.containsKey("timeout") ? (Integer)llm.get("timeout"):60;
        // 配置读取由工厂负责，客户端构建统一由构造器负责。
        LLMClient llmClient = new LLMClient(
                modelId, apiKey, baseUrl,
                // YAML 数值按秒解释，转换成 SDK 接受的 Duration。
                Duration.ofSeconds(timeout));
        // 记录已构建 SDK 客户端。此时尚未验证远端服务或认证是否可用。
        log.info("初始化完成 LLM 客户端，{}",llmClient.client);
        // 把配置好的封装对象交给调用方，供后续多次请求使用。
        return llmClient;
    }

    // 便捷重载，适合在控制台边接收边展示模型回复。
    public String think(List<Message> messages) {
        // 复用完整重载。默认温度为 0.0，并为每个收到的文本片段提供打印回调。
        return think(messages, 0.0, text -> {
            // 片段可能处于一句话中间，使用 print 保留模型原有的换行。
            System.out.print(text);
            // 刷新输出，尽快让终端显示当前片段。
            System.out.flush();
        });
    }

    // 完整重载。调用方提供本轮完整消息、自定义温度和处理文本片段的回调。
    public String think(
            List<Message> messages, double temperature, Consumer<String> onText) {
        // 每次调用都创建独立的请求 Builder，避免不同轮次的参数或消息相互混入。
        ChatCompletionCreateParams.Builder request = ChatCompletionCreateParams.builder()
                // 告诉远端服务选择哪个模型。
                .model(model)
                // 温度影响采样随机性。0.0 通常让输出更稳定，仍可能有变化。
                .temperature(temperature);

        // 按原顺序把内部 Message 转成 SDK 消息。历史由调用方维护。
        for (Message message : messages) {
            // 角色决定消息的用途，SDK 为不同角色提供各自的添加方法。
            switch (message.role()) {
                // 系统消息承载 ReAct 提示词和注入后的 MCP 工具清单。
                case "prompt" -> request.addSystemMessage(message.content());
                // 用户消息承载原始问题。当前 ReAct 也用它承载 Observation。
                case "request" -> request.addUserMessage(message.content());
                // 助手消息保留模型之前的回复，让下一次请求看见先前的 Action。
                case "assistant" -> request.addAssistantMessage(message.content());
                // 当前封装只接受以上三种角色。遇到其他角色时在发送请求前报错。
                default -> throw new IllegalArgumentException(
                        "不支持的消息角色: " + message.role());
            }
        }

        // 累积所有收到的文本片段，供 ReAct 在响应结束后解析完整的 Action。
        StringBuilder result = new StringBuilder();
        // 构建参数并发起流式请求。这是同步读取，离开 try 时会关闭响应。
        try (StreamResponse<ChatCompletionChunk> response = client.chat().completions().createStreaming(request.build())) {
            // 在获得响应对象后记录模型名，随后消费响应流。
            log.info("\uD83E\uDDE0 正在调用 {} 模型...",model);
            // 将响应视为按顺序到达的 ChatCompletionChunk 序列。
            response.stream()
                    // 一个 chunk 可能包含多个候选更新，展开为逐个候选处理。
                    .flatMap(chunk -> chunk.choices().stream())
                    // 只收集索引为 0 的候选，避免把不同候选的文本拼接起来。
                    .filter(choice -> choice.index() == 0)
                    // delta 是本次新增内容。content() 是 Optional，缺少文本时跳过。
                    .flatMap(choice -> choice.delta().content().stream())
                    // 按接收顺序处理文本片段，保留完整回复的原始顺序。
                    .forEachOrdered(text -> {
                        // 每次只拼接增量。例如先收到 Action:，再收到 Finish[...]。
                        result.append(text);
                        // 把增量交给调用方。ReAct 传入空回调，读取完成后才打印整轮结果。
                        onText.accept(text);
                    });
        }
        // 流读完后返回完整文本。Action 解析、MCP 调用和结束判断在 ReActAgent 中完成。
        return result.toString();
    }


    // 客户端的独立演示入口，用于验证一轮普通的聊天请求。
    public static void main(String[] args) {
        // 从 application.yaml 创建演示用客户端。
        LLMClient llm = LLMClient.initialLLMClient();
        // 构造有序消息列表，调用默认重载，边打印片段边积累完整回答。
        String answer = llm.think(List.of(
                // 先设置模型在这次请求中的角色。
                new Message("system", "你是一名 Java 编程助手。"),
                // 再提供用户要完成的实际任务。
                new Message("user", "写一个 Java 快速排序算法。")
        ));
        // 增量打印使用 print，回答结束后主动另起一行。
        System.out.println();
        // length() 返回 Java 字符串的 UTF-16 代码单元数。
        System.out.println("已收到 " + answer.length() + " 个字符。");
    }
}
