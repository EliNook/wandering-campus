# AI Agent / RAG 实现

> 项目最硬核的技术亮点：把守夜人从"被动聊天框"升级成**能自主调用工具的 Agent**。

---

## 为什么做 Agent

### 原来的问题

```
玩家发 "我找到什么线索了"
    → 后端把全量线索拼进 prompt
    → 调 Kimi
    → Kimi 凭空猜（或者"我不确定"）
    → 返回
```

问题：
- **token 浪费**：每次都塞全量线索，线索多了 prompt 爆炸
- **不准确**：AI 不知道玩家真收集了什么，瞎编
- **不可扩展**：加新线索就得改 prompt 模板

### 改造后的 RAG + Agent

```
玩家发 "我找到什么线索了"
    → 后端调 Kimi，带 tools 定义
    → Kimi 自主决定："这个问题需要查库 → 调 query_collected_clues(keyword="")"
    → 后端执行工具（SELECT * FROM clue WHERE chapter=1 AND id IN (已收集的)）
    → 把结果追加到对话
    → 再调一次 Kimi，拿到基于真实数据的回复
    → 返回
```

**核心价值**：Kimi tool-use 协议 + 多轮循环 + 后端查库作为"检索"环节 = 最小可行的 RAG（Retrieval-Augmented Generation）。

---

## 工具定义

后端向 Kimi 声明可用工具列表。目前只有一个工具：

### query_collected_clues

| 字段 | 说明 |
|---|---|
| name | `query_collected_clues` |
| description | 查询玩家当前章节已收集的所有线索，返回每条线索的标题与详细描述。当玩家问「我找到什么线索」「XX线索写了什么」等问题时调用。 |
| 参数 | `keyword: string`（可选）——关键词过滤，不传返回全部 |

### 实际发送给 Kimi 的 JSON

⚠️ **Kimi 的 tool-use 协议与 OpenAI 不完全兼容**（踩了 3 个坑）：

```json
"tools": [
  {
    "type": "function",
    "function": {
      "name": "query_collected_clues",
      "description": "查询玩家当前章节已收集的所有线索...",
      "parameters": {
        "type": "object",
        "properties": {
          "keyword": {
            "type": "string",
            "description": "可选。关键词..."
          }
        }
      }
    }
  }
]
```

**三个容易踩的坑**（Kimi 与 OpenAI 的差异）：

| 坑 | Kimi 实际要求 | OpenAI 文档写的 | Kimi 报错 |
|---|---|---|---|
| ① 顶层 `type` | **必须有** `"type": "function"` | 也要求但可默认 | `unknown tool type: ""` |
| ② `function` 嵌套 | name/description/parameters **必须在嵌套的 `function` 对象里** | OpenAI 是顶层字段 | `function name is invalid` |
| ③ `properties` 类型 | **必须是 JSON object**（`{key: {...}}`） | JSON Schema 标准 | `properties must be an object` |
| ~④ prop 级 `required`~ | ❌ 不能写 | OpenAI 支持但 Kimi 严格校验 | 同上 |

Kimi 返回的 `tool_calls` 格式也必须是：
```json
"tool_calls": [
  { "id": "call_abc", "type": "function", "function": { "name": "...", "arguments": "{\"keyword\":\"台灯\"}" } }
]
```
嵌套结构。arguments 是 **JSON 字符串**（不是 object），后端要 `ObjectMapper.readValue` 解析。

---

## 多轮 Agent 循环（核心逻辑）

```java
private String callKimiWithTools(List<KimiMessage> payload, Long accountId, Long chapterId) {
    int maxToolRounds = 3;                // 防死循环
    for (int round = 0; round <= maxToolRounds; round++) {
        boolean lastRound = round == maxToolRounds;
        KimiResponse resp = doKimiCall(payload, buildTools(), lastRound);
        if (resp == null || resp.choices().isEmpty()) return "（守夜人没有回应。）";

        KimiMsg msg = resp.choices().get(0).message();
        List<KimiToolCall> toolCalls = msg.tool_calls();

        // 分支 1：AI 没调工具 → 直接返回自然语言
        if (toolCalls == null || toolCalls.isEmpty() || lastRound) {
            return msg.content() != null ? msg.content() : "（守夜人沉默了片刻。）";
        }

        // 分支 2：AI 调了工具 → 后端执行，结果追加到对话
        payload.add(new KimiMessage("assistant", msg.content(), toolCalls, null));
        for (KimiToolCall tc : toolCalls) {
            String result = executeToolCall(tc, accountId, chapterId);
            payload.add(new KimiMessage("tool", result, null, tc.id()));
        }
        // 继续循环，把带工具结果的 messages 再发给 Kimi
    }
    return "（守夜人陷入了沉思……）";
}
```

**payload 结构变化**（第一次 vs 后续）：

```
Round 0 payload:
  system: <章节上下文 + 防剧透约束>
  user: "我找到什么线索了"

Kimi 返回 tool_call(query_collected_clues)

Round 1 payload:
  system: <同上>
  user: "我找到什么线索了"
  assistant: null, tool_calls=[{query_collected_clues}]    ← 追加
  tool: "玩家已收集 2 条线索：...                          ← 追加
         - 【亮着的台灯】灯罩底下刻着个「3」..."

Kimi 返回自然语言回复 → 返回
```

---

## 工具执行逻辑

```java
private String executeToolCall(KimiToolCall tc, Long accountId, Long chapterId) {
    // 1. 解析 Kimi 传来的 arguments JSON（可能含 keyword）
    Map<String, Object> args = objectMapper.readValue(tc.function().arguments(), ...);
    String keyword = args.getOrDefault("keyword", "").toString().trim();

    // 2. 查数据库：当前章节全部线索 ∩ 玩家已收集的
    Set<Long> collectedIds = accountClueRepository.findByAccountId(accountId)
        .stream().map(AccountClue::getClueId).collect(toSet());
    List<Clue> collected = clueRepository.findByChapterIdOrderByOrderIndexAsc(chapterId)
        .stream().filter(c -> collectedIds.contains(c.getId()))
        .filter(c -> keyword.isEmpty()
                     || c.getTitle().contains(keyword)
                     || c.getDescription().contains(keyword))
        .toList();

    // 3. 格式化成自然语言文本，作为 tool 角色消息
    if (collected.isEmpty()) return keyword.isEmpty()
        ? "玩家当前章节尚未收集到任何线索。"
        : "玩家收集的线索中没有包含「" + keyword + "」的条目。";
    StringBuilder sb = new StringBuilder("玩家已收集 ")
        .append(collected.size()).append(" 条线索：\n");
    for (Clue c : collected) {
        sb.append("- 【").append(c.getTitle()).append("】");
        if (c.getDescription() != null) sb.append("：").append(c.getDescription());
        sb.append("\n");
    }
    return sb.toString().trim();
}
```

---

## 端到端测试结果

### 测试 1：Agent 自主调工具 ✅

| 步骤 | 结果 |
|---|---|
| 收集线索数 | 2 条（亮着的台灯、同笔迹的签名） |
| 问 AI | "我收集了哪些线索，详细讲讲每条的内容" |
| HTTP 200 | 耗时 **8.0s**（约 2-3 轮 Kimi 调用） |
| 关键词命中 | 4/9（数字、签名、台灯、登记册） |
| 回复内容 | > "灯罩底下刻着个「3」...最后一页日期是 7 号...两条都藏着数字" |

### 测试 2：hint 接口也走 Agent ✅

| 步骤 | 结果 |
|---|---|
| 问 AI | "台灯底座上的数字是什么" |
| HTTP 200 | 耗时 **4.6s** |
| 提示等级 | level 1（2/5 线索） |
| 回复 | > "台灯底座上的数字……那是她留给你的线索，但数字本身不是答案，而是钥匙" |

### 测试 3：没收集线索时 ✅

| 步骤 | 结果 |
|---|---|
| 问 AI | "登记册上那个签名写了什么" |
| 预期 | 工具返回空 → AI 含糊带过 |
| 实际 | AI 没有凭空捏造，回复含糊（因为数据库确实没那条记录） |

---

## 延迟优化（额外工程调优）

改造 Agent 之前就做过一轮延迟优化，现在和 Agent 叠加：

| 优化 | 之前 | 之后 |
|---|---|---|
| 关闭推理模式 + temp 0.6 | 10-18s | 2.5s/轮 |
| max_tokens 封顶 256 | 长回复也卡 8s | 封顶后稳定 |
| Agent 多轮 × Kimi RPM 限制（3次/分钟）| — | 测试时 8s（2轮），提示 4.6s（1轮+短回复） |

---

## 其他 AI 相关工程约束

### 防剧透硬约束

System prompt 里有一段硬约束：
> 本作每个章节都有一个只在好结局（尤其 S 级真结局）才揭示的黑暗反转，你知道它存在，但绝不向玩家透露、暗示或替他总结出真相——保持神秘，把发现的权利留给玩家自己。

AI 确实遵守，测试时不会提前说"林晚是守夜人"或"矿石借活人光"。

### 章节隔离

每次调用都显式传 `chapterId`，AI 只会知道当前章节的线索，不会剧透第二章的内容。

### 线索进度分级

hintLevel 按章节已收集线索数计算（0→3 级），而不是全局。避免第二章的线索影响第一章的提示等级。
