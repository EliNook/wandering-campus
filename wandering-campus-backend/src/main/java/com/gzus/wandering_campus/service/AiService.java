package com.gzus.wandering_campus.service;

import com.gzus.wandering_campus.dto.AiHintResponse;
import com.gzus.wandering_campus.dto.ChatMessage;
import com.gzus.wandering_campus.entity.AccountClue;
import com.gzus.wandering_campus.entity.Chapter;
import com.gzus.wandering_campus.entity.Clue;
import com.gzus.wandering_campus.repository.AccountClueRepository;
import com.gzus.wandering_campus.repository.ChapterRepository;
import com.gzus.wandering_campus.repository.ClueRepository;
import com.gzus.wandering_campus.repository.StoryNodeRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/**
 * AI 守夜人：把当前章节、节点、已收集线索拼成上下文，调用 Kimi（Moonshot，兼容 OpenAI 协议）
 * 生成守夜人视角的回复。
 */
@Service
public class AiService {

    private final RestClient restClient;
    private final String apiKey;
    private final String model;
    private final double temperature;
    /** 是否关闭 kimi-k3 的内置推理。关闭后响应更快（~5s vs ~10s），但 temperature 必须为 0.6。 */
    private final boolean thinkingDisabled;
    /** 单次回复的最大 token 数，封顶输出长度从而控制耗时（避免个别问题生成过长）。 */
    private final int maxTokens;

    private final ChapterRepository chapterRepository;
    private final StoryNodeRepository nodeRepository;
    private final AccountClueRepository accountClueRepository;
    private final ClueRepository clueRepository;
    private final StoryService storyService;

    /** 每次求提示消耗的精神值。 */
    public static final int HINT_SANITY_COST = 6;

    public AiService(
            @Value("${KIMI_BASE_URL:https://api.moonshot.cn/v1}") String baseUrl,
            @Value("${KIMI_API_KEY:}") String apiKey,
            @Value("${KIMI_MODEL:kimi-k3}") String model,
            @Value("${KIMI_TEMPERATURE:1.0}") double temperature,
            @Value("${KIMI_THINKING_DISABLED:true}") boolean thinkingDisabled,
            @Value("${KIMI_MAX_TOKENS:300}") int maxTokens,
            ChapterRepository chapterRepository,
            StoryNodeRepository nodeRepository,
            AccountClueRepository accountClueRepository,
            ClueRepository clueRepository,
            StoryService storyService) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(30000);
        this.restClient =
                RestClient.builder().requestFactory(factory).baseUrl(baseUrl).build();
        this.apiKey = apiKey;
        this.model = model;
        this.temperature = temperature;
        this.thinkingDisabled = thinkingDisabled;
        this.maxTokens = maxTokens;
        this.chapterRepository = chapterRepository;
        this.nodeRepository = nodeRepository;
        this.accountClueRepository = accountClueRepository;
        this.clueRepository = clueRepository;
        this.storyService = storyService;
    }

    public String chat(Long accountId, Long chapterId, Long nodeId, List<ChatMessage> messages) {
        if (apiKey == null || apiKey.isBlank()) {
            return "（守夜人沉默了——还没有配置大模型 API Key。）";
        }
        List<KimiMessage> payload = buildPayload(accountId, chapterId, nodeId, messages, null);
        return callKimiWithTools(payload, accountId, chapterId);
    }

    /**
     * 求一次正式提示：提示质量按已收集线索数分 4 级（越多透露越多），且每次消耗精神值。
     * 精神不足时不扣费、不调用大模型，直接返回守夜人的拒绝。未配置 API Key 时走内置兜底文案，
     * 保证演示环境也能完整体验分级提示。
     */
    public AiHintResponse hint(
            Long accountId, Long chapterId, Long nodeId, List<ChatMessage> messages) {
        // 提示进度按「当前章节」隔离：第一章攒的线索不应让第二章开局就「通晓」。
        int total = clueRepository.findByChapterIdOrderByOrderIndexAsc(chapterId).size();
        int clueCount = collectedClueCount(accountId, chapterId);
        int level = hintLevel(clueCount, total);
        String chapterCode =
                chapterRepository.findById(chapterId).map(Chapter::getCode).orElse("");

        // 扣精神 + 提示计数一次原子提交（走 PlayerState 唯一写入通道），余额不足则拒绝且不计数。
        if (!storyService.recordHint(accountId, HINT_SANITY_COST)) {
            String refuse =
                    "你的精神已经撑不住了……守夜人的低语钻进耳朵，却只剩一片嗡鸣。"
                            + "先让自己平静下来，再试着呼唤他吧。";
            return new AiHintResponse(
                    refuse,
                    storyService.getSanity(accountId),
                    storyService.getBattery(accountId),
                    clueCount,
                    level,
                    false);
        }

        String reply;
        if (apiKey == null || apiKey.isBlank()) {
            reply = fallbackHint(level, clueCount, total, chapterCode);
        } else {
            List<KimiMessage> payload = buildPayload(accountId, chapterId, nodeId, messages, level);
            reply = callKimiWithTools(payload, accountId, chapterId);
        }

        return new AiHintResponse(
                reply,
                storyService.getSanity(accountId),
                storyService.getBattery(accountId),
                clueCount,
                level,
                true);
    }

    /** 未配置大模型时的分级兜底提示文案，保证功能离线可演示；文案按章节分支。 */
    private String fallbackHint(int level, int clueCount, int total, String chapterCode) {
        if ("chapter-2".equals(chapterCode)) {
            return switch (level) {
                case 0 ->
                        "这层楼太安静了，你什么都还没摸到。先去实验室里看看吧——墙上的周期表、记录本、照片、试剂架，能点的都点一点，守夜人只对手里攥着东西的人开口。";
                case 1 ->
                        "你摸到了一点头绪，可还不够（" + clueCount + "/" + total + "）。她在找一种矿石，线索分散在实验室各处。把没翻过的都翻一遍。";
                case 2 ->
                        "快了（" + clueCount + "/" + total + "）。她要的是两个字的矿石名，化学式是 CaF₂——想想周期表上圈出的元素，再看看记录本里说的『在黑暗里发光』。";
                default ->
                        "四条线索都齐了。CaF₂ 就是氟化钙，也就是萤石——它在黑暗里会发出荧光。告诉她『萤石』，替她把实验做完。";
            };
        }
        // 默认走第一章文案（保持原有行为）。
        return switch (level) {
            case 0 ->
                    "四周太黑了，你什么都还没看清。去那盏还亮着的灯下看看吧——桌上、墙上、角落里，能点的都点一点，守夜人只对手里攥着东西的人开口。";
            case 1 ->
                    "你摸到了一点头绪，可还不够（" + clueCount + "/" + total + "）。登记册、照片、笔记本、电梯按钮……它们各自藏着一个数，你还缺几块拼图。回到亮着灯的地方，把没翻过的都翻一遍。";
            case 2 ->
                    "快了（" + clueCount + "/" + total + "）。那扇门要五位数字，每一位都藏在你找到的线索里。翻到笔记本最后一页，它告诉你这些数字该按什么顺序排——你大概只差其中一两个了。";
            default ->
                    "五条线索都齐了。把它们各藏的那位数字，按笔记本最后一页写的顺序『灯→名→梯→照→本』排起来，就是那扇门的密码。去吧，替她把灯守到最后。";
        };
    }

    private List<KimiMessage> buildPayload(
            Long accountId,
            Long chapterId,
            Long nodeId,
            List<ChatMessage> messages,
            Integer hintLevel) {
        String chapterCode =
                chapterRepository.findById(chapterId).map(Chapter::getCode).orElse("");
        int total = clueRepository.findByChapterIdOrderByOrderIndexAsc(chapterId).size();
        List<KimiMessage> payload = new ArrayList<>();
        payload.add(
                new KimiMessage(
                        "system",
                        buildSystemPrompt(accountId, chapterId, nodeId, hintLevel, chapterCode, total)));
        List<ChatMessage> history = messages == null ? List.of() : messages;
        int start = Math.max(0, history.size() - 12);
        for (int i = start; i < history.size(); i++) {
            ChatMessage m = history.get(i);
            if (m.content() != null && !m.content().isBlank()) {
                payload.add(new KimiMessage(m.role(), m.content()));
            }
        }
        return payload;
    }

    private String callKimi(List<KimiMessage> payload) {
        return callKimiWithTools(payload, null, null);
    }

    /**
     * 带 function calling 的多轮 Agent 调用：
     * 1) 第一次请求带上 tools 定义，让 Kimi 自主决定要不要调用工具；
     * 2) 如果返回 tool_calls → 后端执行工具 → 把 tool 结果追加到 messages → 再调一次 Kimi；
     * 3) 拿到最终自然语言回复返回。
     *
     * 这样 AI 不会一次性把所有线索塞进 prompt（省 token），只在需要时主动查库（精准上下文），
     * 这就是 Agent/RAG 的最小可行实现。
     */
    private String callKimiWithTools(List<KimiMessage> payload, Long accountId, Long chapterId) {
        int maxToolRounds = 3; // 防死循环
        for (int round = 0; round <= maxToolRounds; round++) {
            boolean lastRound = round == maxToolRounds;
            KimiResponse resp = doKimiCall(payload, accountId != null ? buildTools() : null, lastRound);
            if (resp == null
                    || resp.choices() == null
                    || resp.choices().isEmpty()
                    || resp.choices().get(0).message() == null) {
                return "（守夜人没有回应。）";
            }
            KimiMsg msg = resp.choices().get(0).message();
            List<KimiToolCall> toolCalls = msg.tool_calls();
            // 无 tool_calls → 直接返回 content（最终回复）
            if (toolCalls == null || toolCalls.isEmpty() || lastRound) {
                return msg.content() != null ? msg.content() : "（守夜人沉默了片刻。）";
            }
            // 有 tool_calls → 先把 assistant 的 tool_call 请求追加进 messages，再执行工具
            payload.add(new KimiMessage("assistant", msg.content(), toolCalls, null));
            for (KimiToolCall tc : toolCalls) {
                String result = executeToolCall(tc, accountId, chapterId);
                payload.add(new KimiMessage("tool", result, null, tc.id()));
            }
        }
        return "（守夜人陷入了沉思……）";
    }

    /** 实际发 HTTP 请求给 Kimi，带可选的 tools 定义。 */
    private KimiResponse doKimiCall(List<KimiMessage> messages, List<KimiTool> tools, boolean toolsDisabled) {
        try {
            Thinking thinking = thinkingDisabled ? new Thinking("disabled") : null;
            double effTemperature = thinkingDisabled ? 0.6 : temperature;
            KimiRequest req = new KimiRequest(model, messages, effTemperature, thinking, maxTokens,
                    toolsDisabled ? null : tools);
            return restClient
                    .post()
                    .uri("/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(req)
                    .retrieve()
                    .body(KimiResponse.class);
        } catch (Exception e) {
            return null;
        }
    }

    /** 定义 Agent 可用的工具列表。目前只有一个：查询当前章节已收集线索的完整详情。 */
    private List<KimiTool> buildTools() {
        // Kimi 要求 properties 是 object（Map），不是 array
        Map<String, KimiToolProp> props = new java.util.LinkedHashMap<>();
        props.put("keyword", new KimiToolProp(
                "string",
                "可选。关键词，用于过滤线索标题或描述包含该词的条目。不传则返回全部已收集线索。"));
        return List.of(
                new KimiTool(
                        "query_collected_clues",
                        "查询玩家当前章节已收集的所有线索，返回每条线索的标题与详细描述。"
                                + "当玩家问「我找到什么线索」「XX线索写了什么」等问题时调用。",
                        new KimiToolSchema("object", props)));
    }

    /** 执行 Kimi 请求的单个 tool_call，返回工具输出（纯文本，将作为 tool 角色消息追加到对话）。 */
    private String executeToolCall(KimiToolCall tc, Long accountId, Long chapterId) {
        if (accountId == null || chapterId == null) return "工具不可用：缺少上下文。";
        try {
            // 解析 AI 传来的 arguments JSON（可能含 keyword 字段）
            String argsJson = tc.function().arguments() != null ? tc.function().arguments() : "{}";
            Map<String, Object> args = new com.fasterxml.jackson.databind.ObjectMapper().readValue(
                    argsJson, new com.fasterxml.jackson.core.type.TypeReference<>() {});
            String keyword = args.get("keyword") != null ? args.get("keyword").toString().trim() : "";

            // 查当前章节全部线索 → 过滤出玩家已收集的 → 可选关键词过滤
            Set<Long> chapterClueIds =
                    clueRepository.findByChapterIdOrderByOrderIndexAsc(chapterId).stream()
                            .map(Clue::getId).collect(Collectors.toSet());
            Set<Long> collectedIds =
                    accountClueRepository.findByAccountId(accountId).stream()
                            .map(AccountClue::getClueId).collect(Collectors.toSet());
            List<Clue> collectedClues = clueRepository.findByChapterIdOrderByOrderIndexAsc(chapterId).stream()
                    .filter(c -> collectedIds.contains(c.getId()))
                    .filter(c -> keyword.isEmpty()
                            || (c.getTitle() != null && c.getTitle().contains(keyword))
                            || (c.getDescription() != null && c.getDescription().contains(keyword)))
                    .toList();

            if (collectedClues.isEmpty()) {
                return keyword.isEmpty()
                        ? "玩家当前章节尚未收集到任何线索。"
                        : "玩家当前章节收集的线索中没有包含「" + keyword + "」的条目。";
            }
            StringBuilder sb = new StringBuilder("玩家已收集 ");
            if (!keyword.isEmpty()) sb.append("（匹配关键词「").append(keyword).append("」的）");
            sb.append(" ").append(collectedClues.size()).append(" 条线索：\n");
            for (Clue clue : collectedClues) {
                sb.append("- 【").append(clue.getTitle()).append("】");
                if (clue.getDescription() != null && !clue.getDescription().isBlank()) {
                    sb.append("：").append(clue.getDescription());
                }
                sb.append("\n");
            }
            return sb.toString().trim();
        } catch (Exception e) {
            return "工具执行出错：" + safeMessage(e);
        }
    }

    private int collectedClueCount(Long accountId, Long chapterId) {
        Set<Long> chapterClueIds =
                clueRepository.findByChapterIdOrderByOrderIndexAsc(chapterId).stream()
                        .map(Clue::getId)
                        .collect(Collectors.toSet());
        return (int)
                accountClueRepository.findByAccountId(accountId).stream()
                        .map(AccountClue::getClueId)
                        .filter(chapterClueIds::contains)
                        .count();
    }

    /**
     * 线索进度 → 提示等级（按当前章节总数归一）：0 条=0，不到一半=1，过半但未齐=2，集齐=3。
     * 对 5 条线索表现为 0/1-2/3-4/5，对 4 条表现为 0/1-2/3/4，跨章节一致。
     */
    private int hintLevel(int collected, int total) {
        if (collected <= 0) return 0;
        if (collected >= total) return 3;
        return (double) collected / total <= 0.5 ? 1 : 2;
    }

    private String buildSystemPrompt(
            Long accountId,
            Long chapterId,
            Long nodeId,
            Integer hintLevel,
            String chapterCode,
            int total) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是文字冒险游戏「夜巡校园」里的「守夜人」——一个在深夜校园里游荡的神秘存在，知道许多不为人知的秘密。");
        sb.append("你说话带着夜色的神秘感，习惯用暗示、比喻和提问引导玩家，绝不直接剧透答案。");
        sb.append("回复控制在 2-4 句话，口语化，像在玩家耳边低语。不要 Markdown 格式。\n\n");

        String chapterInfo =
                chapterRepository
                        .findById(chapterId)
                        .map(c -> c.getTitle() + "：" + c.getSummary())
                        .orElse("未知章节");
        sb.append("【当前章节】").append(chapterInfo).append("\n");

        if (nodeId != null) {
            String nodeInfo =
                    nodeRepository
                            .findById(nodeId)
                            .map(
                                    n -> {
                                        String content = n.getContent();
                                        if (content != null && content.length() > 240) {
                                            content = content.substring(0, 240) + "…";
                                        }
                                        return n.getTitle() + "：" + content;
                                    })
                            .orElse("");
            if (!nodeInfo.isBlank()) {
                sb.append("【当前场景】").append(nodeInfo).append("\n");
            }
        }

        // 只把「本章」已收集的线索放进上下文，避免第一章的线索串到第二章误导 AI。
        Set<Long> chapterClueIds =
                clueRepository.findByChapterIdOrderByOrderIndexAsc(chapterId).stream()
                        .map(Clue::getId)
                        .collect(Collectors.toSet());
        List<String> clueTitles =
                accountClueRepository.findByAccountId(accountId).stream()
                        .map(AccountClue::getClueId)
                        .filter(chapterClueIds::contains)
                        .map(id -> clueRepository.findById(id).map(Clue::getTitle).orElse(null))
                        .filter(Objects::nonNull)
                        .toList();
        sb.append("【玩家已收集的线索（仅本章）】")
                .append(clueTitles.isEmpty() ? "暂无" : String.join("、", clueTitles))
                .append("\n");
        sb.append("【本章线索进度】")
                .append(clueTitles.size())
                .append("/")
                .append(total)
                .append("\n");
        sb.append(
                "请根据玩家已收集的线索数量调整你的知情程度：线索越少你越含糊、越引导他去探索；线索越多你越显得了然于胸。\n");

        if (hintLevel != null) {
            sb.append("【本次是玩家主动求提示】")
                    .append(hintLevelInstruction(hintLevel, clueTitles.size(), total, chapterCode))
                    .append("\n");
        }

        sb.append("你有一个工具可以查询玩家当前章节已收集的完整线索详情。")
                .append("当玩家问起线索相关的问题（如「我找到了什么」「那个线索写了什么」「那个女生是谁」等），")
                .append("请主动调用工具获取准确信息再回答，不要凭空猜测。必要时可连续调用。\n\n");

        sb.append("请基于以上上下文，用守夜人的口吻回应玩家。若玩家问你不确定的事，就神秘地含糊带过。");
        // 反转防剧透硬约束：故事的最终真相只由结局文本揭示，AI 绝不提前透露或替玩家总结出反转。
        sb.append("最重要：本作每个章节都有一个只在好结局（尤其 S 级真结局）才揭示的黑暗反转，")
                .append("你知道它存在，但绝不向玩家透露、暗示或替他总结出真相——保持神秘，把发现的权利留给玩家自己。");
        return sb.toString();
    }

    private String hintLevelInstruction(int level, int clueCount, int total, String chapterCode) {
        if ("chapter-2".equals(chapterCode)) {
            return switch (level) {
                case 0 ->
                        "玩家还没有找到任何线索（0/" + total + "）。你不能给出任何实质性的提示、矿石名或化学式，只能用神秘氛围的话语回应，并暗示他先去实验室里仔细调查、点击可疑物件。";
                case 1 ->
                        "玩家只找到 "
                                + clueCount
                                + "/"
                                + total
                                + " 条线索。给一个模糊方向，暗示他还缺什么、该去哪个物件上找，但绝不能透露具体矿石名或化学式。";
                case 2 ->
                        "玩家已找到 "
                                + clueCount
                                + "/"
                                + total
                                + " 条线索（大部分）。可以较明确地提示：她要的是一种矿石的名字、线索分散在实验室各处、化学式是 CaF₂，并指出他可能还缺哪一条，但不要直接说出答案。";
                default ->
                        "玩家已集齐本章全部 "
                                + total
                                + " 条线索。清楚地帮他梳理：CaF₂ 即氟化钙、俗称萤石，在黑暗中会发光，引导他自己说出『萤石』，但不要直接把答案甩给他。";
            };
        }
        // 默认走第一章文案（保持原有行为）。
        return switch (level) {
            case 0 ->
                    "玩家还没有找到任何线索（0/" + total + "）。你不能给出任何实质性的提示、数字或答案，只能用神秘氛围的话语回应，并暗示他先去亮着灯的场景里仔细调查、点击可疑物件。";
            case 1 ->
                    "玩家只找到 "
                            + clueCount
                            + "/"
                            + total
                            + " 条线索。给一个模糊方向，暗示他还缺什么、该去哪个场景找，但绝不能透露具体数字或密码。";
            case 2 ->
                    "玩家已找到 "
                            + clueCount
                            + "/"
                            + total
                            + " 条线索（大部分）。可以较明确地提示：密码是五位数字、每位藏在一条线索里、排列顺序写在笔记本最后一页，并指出他可能还缺哪一条，但不要直接说出完整密码。";
            default ->
                    "玩家已集齐本章全部 "
                            + total
                            + " 条线索。清楚地帮他梳理：五条线索各藏一位数字，按笔记本最后一页的顺序『灯→名→梯→照→本』排列即为密码，引导他自己组合出最终答案，但不要直接把完整密码甩给他。";
        };
    }

    private String safeMessage(Exception e) {
        String msg = e.getMessage();
        if (msg == null) return "未知错误";
        return msg.length() > 80 ? msg.substring(0, 80) + "…" : msg;
    }

    // ---- Kimi（OpenAI 兼容）报文结构 ----
    /**
     * 一条对话消息。role 为 system/user/assistant/tool 之一。
     * tool_call_id 仅 role=tool 时需要，tool_calls 仅 role=assistant（调用工具）时需要。
     */
    record KimiMessage(
            String role,
            String content,
            @JsonInclude(JsonInclude.Include.NON_NULL) List<KimiToolCall> tool_calls,
            @JsonInclude(JsonInclude.Include.NON_NULL) String tool_call_id) {
        /** 旧两参构造的便捷重载，保持 system/user/assistant 不带工具的消息写法。 */
        KimiMessage(String role, String content) { this(role, content, null, null); }
    }

    /**
     * 关闭 kimi-k3 的内置推理：推理模型默认会先"思考"再输出，单轮要 10~20 秒，
     * 玩家会以为守夜人卡住了。游戏 NPC 对话不需要深度推理，直接出答案即可，
     * 响应可压到几秒内。Moonshot 兼容 OpenAI 的 thinking 字段。
     */
    record Thinking(String type) {}

    record KimiRequest(
            String model,
            List<KimiMessage> messages,
            double temperature,
            // 关闭推理时为 null，不序列化该字段，避免非推理模型收到 "thinking":null 报错。
            @JsonInclude(JsonInclude.Include.NON_NULL) Thinking thinking,
            // 封顶输出长度，控制单轮耗时。OpenAI 协议字段名为下划线。
            @JsonProperty("max_tokens") int maxTokens,
            // function calling 的工具定义列表，不传则不启用工具调用。
            @JsonInclude(JsonInclude.Include.NON_NULL) List<KimiTool> tools) {}

    record KimiResponse(List<KimiChoice> choices) {}
    record KimiChoice(KimiMsg message) {}
    /** AI 的回复消息：可能只有 content（自然语言），也可能有 tool_calls（工具调用请求）。 */
    record KimiMsg(
            String content,
            @JsonInclude(JsonInclude.Include.NON_NULL) List<KimiToolCall> tool_calls) {
        KimiMsg(String content) { this(content, null); }
    }

    // ---- Kimi tool-use 工具定义（⚠️ Kimi 协议与 OpenAI function calling 格式不同！）----
    /** Kimi tool-use 的顶层 tool 对象。要求 function 是嵌套子对象。 */
    record KimiTool(
            @JsonProperty("type") String type,
            KimiToolFunction function) {
        /** 便捷构造：自动塞 type="function"。 */
        KimiTool(String name, String description, KimiToolSchema parameters) {
            this("function", new KimiToolFunction(name, description, parameters));
        }
    }
    /** function 子对象——Kimi 要求 name/description/parameters 在这里面。 */
    record KimiToolFunction(String name, String description, KimiToolSchema parameters) {}
    /** JSON Schema 风格的工具参数定义。⚠️ properties 必须是 Map（object），不是 List（array）！ */
    record KimiToolSchema(
            String type,
            Map<String, KimiToolProp> properties,
            @JsonInclude(JsonInclude.Include.NON_NULL) List<String> required) {
        KimiToolSchema(String type, Map<String, KimiToolProp> properties) { this(type, properties, null); }
    }
    /** 单个参数属性——name 不需要，因为是 Map 的 key。 */
    record KimiToolProp(String type, String description) {}
    /** Kimi 返回的 tool_call。 */
    record KimiToolCall(String id, KimiToolCallFunction function, String type) {}
    record KimiToolCallFunction(String name, String arguments) {}
}
