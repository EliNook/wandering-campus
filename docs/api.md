# REST API

Base URL: `http://localhost:8080`

除 `/api/auth/**` 外，所有接口需在请求头带 `Authorization: Bearer <token>`。

---

## 认证 `/api/auth`

### POST `/api/auth/register` — 注册

```json
{ "identifier": "用户名或邮箱", "password": "至少 8 位" }
```
响应 `201`：
```json
{ "id": 1, "username": "...", "email": null, "createdAt": "..." }
```

### POST `/api/auth/login` — 登录

```json
{ "identifier": "用户名或邮箱", "password": "..." }
```
响应 `200`：
```json
{ "token": "eyJhbGciOi...", "user": { "id": 1, "username": "...", ... } }
```

### GET `/api/auth/me` — 当前用户
响应 `200`：同上 user 对象。

### POST `/api/auth/logout` — 登出
响应 `204 No Content`。

---

## 剧情 `/api/story`

### GET `/api/story/chapters` — 章节列表
响应 `200`：
```json
[ { "id": 1, "code": "ch1", "title": "旧图书馆·四楼", ... } ]
```

### GET `/api/story/chapters/{chapterId}/entry` — 进入章节
返回章节起始节点（重置该章节 PlayerState）：
```json
{ "id": 593, "type": "START", "title": "...", "content": "...", "choices": [...] }
```

### GET `/api/story/nodes/{nodeId}` — 获取节点详情
响应结构同上；若该节点带线索（`clue_id != null`），**后端自动 collect** 并在响应中加 `"newClue": {...}` 字段。

### POST `/api/story/choices` — 执行选项
```json
{ "nodeId": 593, "choiceIndex": 0 }
```
响应：跳转后的目标节点 + 应用 sanity/battery 变化后的 PlayerState。

### POST `/api/story/puzzle` — 提交谜题答案
```json
{ "nodeId": 620, "answer": "37419" }
```
响应：
```json
{
  "success": true,
  "rating": "S",
  "totalScore": 95,
  "storyNode": { "id": 700, "type": "ENDING", ... },
  "epilogue": "S 级专属尾声文本（仅 S 级有）",
  "hints": [ "数字藏在台灯底座...", ... ],
  "attemptsRemaining": 3
}
```

### POST `/api/story/explore` — 探索场景物件
```json
{ "nodeId": 610, "objectCode": "lamp" }
```
响应：若该物件对应一条未收集的线索 → `{ "collected": true, "clue": {...}, "feedback": "..." }`；若已收集 → `{ "collected": false }`。

---

## 线索 `/api/clues`

### GET `/api/clues?chapterId={id}` — 章节全部线索
响应 `200`：
```json
[ { "id": 1, "title": "亮着的台灯", "description": "...", "collected": true, ... } ]
```
每条包含 `collected: boolean` 标记玩家是否已收集。

### POST `/api/clues/{clueId}/collect` — 手动收集
响应 `200`：
```json
{ "collected": true, "clue": { ... } }
```
重复收集返回 `{ "collected": false }`。

---

## AI `/api/ai`（⭐ Agent 核心）

### POST `/api/ai/chat` — 自由对话
```json
{
  "chapterId": 1,
  "nodeId": 620,
  "messages": [
    { "role": "user", "content": "我找到什么线索了？" }
  ]
}
```
响应 `200`：
```json
{ "reply": "灯罩底下刻着个「3」...（守夜人口吻的回复）" }
```

**内部流程**：
1. 后端构建 system prompt（章节上下文 + 玩家已收集线索摘要）
2. 调用 Kimi，**带 `tools` 定义**（query_collected_clues）
3. 如果 Kimi 返回 `tool_calls` → 后端执行工具查数据库 → 追加到对话 → 再调一次 Kimi
4. 拿到最终自然语言回复返回

### POST `/api/ai/hint` — 分级提示
请求同上，响应多几个字段：
```json
{
  "reply": "试试把台灯底座上的数字按登记册的顺序排一下...",
  "hintLevel": 2,
  "clueCount": 2,
  "success": true
}
```

提示等级按当前章节已收集线索数计算：
- 0 条 → level 0（模糊提醒）
- 1-2 条 → level 1（较模糊的方向）
- 3 条 → level 2（较具体的提示）
- 4-5 条 → level 3（接近答案的线索）

每次 hint 调用递增 `hint_count`（影响最终评级，每多一次扣 5 分）。

---

## 存档 `/api/saves`

### GET `/api/saves` — 存档列表
响应 `200`：
```json
[ { "id": 1, "slotIndex": 1, "label": "...", "chapterId": 1, "currentNodeId": 620, "savedAt": "..." } ]
```

### POST `/api/saves` — 存新档
```json
{ "slotIndex": 1, "label": "图书馆四楼", "chapterId": 1, "currentNodeId": 620, "data": "{...}" }
```

### DELETE `/api/saves/{id}` — 删档
响应 `204`。

---

## 错误响应格式

所有错误统一：
```json
{ "status": 401, "key": "UNAUTHORIZED", "message": "未登录或登录凭据无效" }
```

| key | HTTP | 触发场景 |
|---|---|---|
| UNAUTHORIZED | 401 | Token 无效 / 过期 / 缺失 |
| VALIDATION_ERROR | 400 | 参数校验失败 |
| NOT_FOUND | 404 | 章节/节点/线索不存在 |
| CONFLICT | 409 | 账号已存在 |
| INTERNAL_ERROR | 500 | AI 服务不可用 / 其他异常 |
