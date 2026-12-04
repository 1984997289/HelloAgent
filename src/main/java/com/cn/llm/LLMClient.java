package com.cn.llm;
import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.core.http.StreamResponse;
import com.openai.models.chat.completions.ChatCompletionChunk;
import com.openai.models.chat.completions.ChatCompletionCreateParams;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.InputStream;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public final class LLMClient {
    private static final Logger log = LoggerFactory.getLogger(LLMClient.class);


//    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(HelloAgentsLLM.class);

    public record Message(String role, String content) {
    }

    private final String model;
    private final OpenAIClient client;

    public LLMClient(
            String model, String apiKey, String baseUrl, Duration timeout) {
        this.model = model;
        this.client = OpenAIOkHttpClient.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .timeout(timeout)
                .build();
    }

    public static LLMClient initialLLMClient() {
        InputStream resourceAsStream = LLMClient.class.getResourceAsStream("/application.yaml");
        Yaml yaml = new Yaml(new SafeConstructor(new LoaderOptions()));
        Map<?,?> root = yaml.load(resourceAsStream);
        Map<?,?> llm = (Map<?,?>)root.get("llm");
        String modelId =(String) llm.get("model-id");
        String apiKey =(String) llm.get("api-key");
        String baseUrl =(String) llm.get("base-url");
        Integer timeout = llm.containsKey("timeout") ? (Integer)llm.get("timeout"):60;
        LLMClient llmClient = new LLMClient(
                modelId, apiKey, baseUrl,
                Duration.ofSeconds(timeout));
        log.info("初始化完成 LLM 客户端，{}",llmClient.client);
        return llmClient;
    }

    public String think(List<Message> messages) {
        return think(messages, 0.0, text -> {
            System.out.print(text);
            System.out.flush();
        });
    }

    public String think(
            List<Message> messages, double temperature, Consumer<String> onText) {
        ChatCompletionCreateParams.Builder request = ChatCompletionCreateParams.builder()
                .model(model)
                .temperature(temperature);

        for (Message message : messages) {
            switch (message.role()) {
                case "system" -> request.addSystemMessage(message.content());
                case "user" -> request.addUserMessage(message.content());
                case "assistant" -> request.addAssistantMessage(message.content());
                default -> throw new IllegalArgumentException(
                        "不支持的消息角色: " + message.role());
            }
        }

        StringBuilder result = new StringBuilder();
        try (StreamResponse<ChatCompletionChunk> response = client.chat().completions().createStreaming(request.build())) {
            log.info("\uD83E\uDDE0 正在调用 {} 模型...",model);
            response.stream()
                    .flatMap(chunk -> chunk.choices().stream())
                    .filter(choice -> choice.index() == 0)
                    .flatMap(choice -> choice.delta().content().stream())
                    .forEachOrdered(text -> {
                        result.append(text);
                        onText.accept(text);
                    });
        }
        return result.toString();
    }


    public static void main(String[] args) {
        LLMClient llm = LLMClient.initialLLMClient();
        String answer = llm.think(List.of(
                new Message("system", "你是一名 Java 编程助手。"),
                new Message("user", "写一个 Java 快速排序算法。")
        ));
        System.out.println();
        System.out.println("已收到 " + answer.length() + " 个字符。");
    }
}
