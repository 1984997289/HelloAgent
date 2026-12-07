package com.cn.llm;

import com.cn.mcp.client.TaskMcpClient;
import io.modelcontextprotocol.modern.McpSchema.TextContent;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 用 Java 规则规划并执行“取每页首位成员”任务。 */
public final class PlanSloveAgent {
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private final McpSyncClient mcp;

    public PlanSloveAgent(McpSyncClient mcp) {
        this.mcp = mcp;
    }

    public record FirstMember(int page, String name) {}

    private record Plan(int pageSize, int lastPage) {}

    public List<FirstMember> run(int pageSize) {
        if (pageSize < 1) {
            throw new IllegalArgumentException("每页条数必须为正整数");
        }

        // 先读第一页确定计划的范围。执行时复用这份结果。
        JsonNode firstPage = fetchPage(1, pageSize);
        JsonNode pages = firstPage.path("pages");
        if (!pages.isIntegralNumber() || !pages.canConvertToInt() || pages.intValue() < 0) {
            throw new IllegalStateException("第一页的 pages 不是有效的总页数");
        }

        Plan plan = new Plan(pageSize, pages.intValue());
        System.out.printf("[Plan] 每页 %d 条，共 %d 页，每页取首位成员%n",
                plan.pageSize(), plan.lastPage());
        return solve(plan, firstPage);
    }

    private List<FirstMember> solve(Plan plan, JsonNode firstPage) {
        List<FirstMember> members = new ArrayList<>();
        for (long page = 1; page <= plan.lastPage(); page++) {
            int pageNumber = (int) page;
            JsonNode result = pageNumber == 1 ? firstPage : fetchPage(pageNumber, plan.pageSize());
            JsonNode first = result.path("records").path(0);
            if (first.isMissingNode() && plan.lastPage() == 1 && result.path("records").isEmpty()) {
                return List.of();
            }
            JsonNode name = first.path("name");
            if (!name.isString() || name.asText().isBlank()) {
                throw new IllegalStateException("第 " + page + " 页缺少首位成员姓名");
            }
            members.add(new FirstMember(pageNumber, name.asText()));
            System.out.printf("[Solve] 已处理第 %d/%d 页%n", page, plan.lastPage());
        }
        return List.copyOf(members);
    }

    private JsonNode fetchPage(int page, int pageSize) {
        var result = mcp.tool("get_members").arguments(Map.of("page", page, "pageSize", pageSize)).call();
        String text = result.content().stream()
                .filter(TextContent.class::isInstance)
                .map(TextContent.class::cast)
                .map(TextContent::text)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("第 " + page + " 页没有文本结果"));
        if (Boolean.TRUE.equals(result.isError())) {
            throw new IllegalStateException("第 " + page + " 页查询失败，" + text);
        }

        JsonNode data = JSON.readTree(text);
        if (data == null || data.path("page").asInt(-1) != page
                || data.path("pageSize").asInt(-1) != pageSize || !data.path("records").isArray()) {
            throw new IllegalStateException("第 " + page + " 页返回的分页数据无效");
        }
        return data;
    }

    public static void main(String[] args) {
        int pageSize = args.length == 0 ? 10 : Integer.parseInt(args[0]);
        var agent = new PlanSloveAgent(new TaskMcpClient().initial());
        List<FirstMember> members = agent.run(pageSize);
        if (members.isEmpty()) {
            System.out.println("没有成员");
        }
        for (FirstMember member : members) {
            System.out.printf("第 %d 页首位成员：%s%n", member.page(), member.name());
        }
    }
}