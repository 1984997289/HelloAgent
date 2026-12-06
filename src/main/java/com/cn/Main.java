package com.cn;

import com.cn.llm.LLMClient;
import com.cn.llm.ReActAgent;
import com.cn.mcp.client.TaskMcpClient;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        String question = "请查询出每页的第一个用户，在每页固定数量10条的情况下";
        if (question.isEmpty()) {
            Scanner console = new Scanner(System.in);
            do {
                System.out.print("请输入问题：");
                System.out.flush();
                if (!console.hasNextLine()) return;
                question = console.nextLine().strip();
            } while (question.isEmpty());
        }

        LLMClient llm = LLMClient.initialLLMClient();
        McpSyncClient initial = new TaskMcpClient().initial();

        var agent = new ReActAgent(llm, initial, 3);
        System.out.println(agent.run(question));
    }
}
