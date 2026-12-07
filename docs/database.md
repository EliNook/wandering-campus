# 数据库设计

MySQL 8，共 **9 张表**。DDL 在 `wandering-campus-backend/src/main/resources/schema.sql`，初始剧情播种数据在 `data.sql`。

## ER 关系概览

```
accounts ──┬── player_state (1:1, account_id 唯一)
           │
           ├── save_slot (1:N)
           │
           └── account_clue (M:N) ── clues ── chapters (N:1)

chapters ──┬── story_node (1:N) ── story_choice (1:N)
           │
           └── clues (1:N)

story_node.clue_id ──► clues.id     (到达节点自动发现线索)
story_node.puzzle_success_node_id ──► story_node.id
story_node.puzzle_fail_node_id ──► story_node.id
```

---

## 表详情

### 1. `accounts` — 用户账号

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK AUTO_INCREMENT | |
| identifier | VARCHAR(100) | **UNIQUE, NOT NULL** | 登录标识（用户名/邮箱） |
| password | VARCHAR(100) | NOT NULL | BCrypt 哈希 |
| email | VARCHAR(200) | | 可选 |
| created_at | DATETIME | | |

### 2. `player_state` — 玩家章节状态

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK AUTO_INCREMENT | |
| account_id | BIGINT | UNIQUE, FK→accounts.id | 每个账号一条记录 |
| sanity | INT | NOT NULL, default 100 | 精神值 0-100 |
| battery | INT | NOT NULL, default 100 | 电量 0-100 |
| hint_count | INT | NOT NULL, default 0 | 累计 AI 提示次数 |

> ⚠️ 进入新章节时应重置（业务层处理）。

### 3. `chapter` — 章节

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK AUTO_INCREMENT | |
| code | VARCHAR(30) | **UNIQUE, NOT NULL** | 如 ch1, ch2 |
| title | VARCHAR(100) | NOT NULL | 显示名 |
| description | TEXT | | 章节简介 |
| order_index | INT | NOT NULL | 排序 |
| total_clues | INT | NOT NULL | 该章节线索总数（用于评级） |

### 4. `story_node` — 剧情节点（核心表）

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK AUTO_INCREMENT | |
| chapter_id | BIGINT | NOT NULL, FK→chapter.id | 章节归属 |
| code | VARCHAR(60) | **UNIQUE, NOT NULL** | 剧本引用码如 n1 |
| title | VARCHAR(80) | NOT NULL | 显示标题 |
| content | TEXT | NOT NULL | 正文 |
| type | VARCHAR(20) | NOT NULL | START / NORMAL / ENDING |
| clue_id | BIGINT | FK→clue.id | 到达自动发现的线索（可空） |
| puzzle_password | VARCHAR(40) | | 谜题答案（非空=该节点是谜题节点） |
| puzzle_type | VARCHAR(20) | | PASSWORD（数字）/ KEYWORD（文本） |
| puzzle_success_node_id | BIGINT | FK→story_node.id | 答对跳这里 |
| puzzle_fail_node_id | BIGINT | FK→story_node.id | 答错跳这里 |
| puzzle_hint | VARCHAR(200) | | 给玩家的密码提示 |
| puzzle_max_attempts | INT | default 3 | 最多尝试次数 |
| scene_objects | TEXT | | JSON 数组，可探索物件（非空时线索不自动收集） |
| order_index | INT | NOT NULL | 章节内排序 |

### 5. `story_choice` — 节点选项

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK AUTO_INCREMENT | |
| node_id | BIGINT | NOT NULL, FK→story_node.id | 所属节点 |
| text | VARCHAR(200) | NOT NULL | 选项显示文本 |
| target_node_id | BIGINT | NOT NULL, FK→story_node.id | 跳转到 |
| sanity_delta | INT | default 0 | 精神值变化（负=消耗） |
| battery_delta | INT | default 0 | 电量变化 |
| order_index | INT | NOT NULL | 节点内排序 |

### 6. `clue` — 线索

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK AUTO_INCREMENT | |
| chapter_id | BIGINT | NOT NULL, FK→chapter.id | |
| code | VARCHAR(40) | **UNIQUE, NOT NULL** | **全局唯一**（跨章节不可重码），如 clue-c1-1, clue-c2-1 |
| title | VARCHAR(100) | NOT NULL | 线索标题 |
| description | TEXT | | 详细描述 |
| order_index | INT | NOT NULL | 章节内排序 |

### 7. `account_clue` — 线索收集关联

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK AUTO_INCREMENT | |
| account_id | BIGINT | NOT NULL, FK→accounts.id | |
| clue_id | BIGINT | NOT NULL, FK→clue.id | |
| collected_at | DATETIME | NOT NULL | 收集时间 |

**复合唯一约束**：`(account_id, clue_id)` 防止重复收集。

### 8. `save_slot` — 存档

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT | PK AUTO_INCREMENT | |
| account_id | BIGINT | NOT NULL, FK→accounts.id | |
| chapter_id | BIGINT | FK→chapter.id | |
| current_node_id | BIGINT | FK→story_node.id | 存档时所在节点 |
| slot_index | INT | NOT NULL | 槽位号 1-5 |
| label | VARCHAR(100) | | 存档标签 |
| data | TEXT | | 存档 JSON（快照） |
| saved_at | DATETIME | NOT NULL | |

### 9. `images` — （早期遗留，可忽略）

用于存储上传图片的元数据。当前剧情全用文字 + emoji，此表基本不用。

---

## 章节播种数据速查

### 第一章「旧图书馆·四楼」

- **章节 ID**: 1
- **总线索**: 5
- **谜题节点**: 密码锁节点
- **谜题类型**: PASSWORD（数字密码）
- **正确密码**: `37419`
- **好结局节点**: puzzle_success_node_id（S 级解锁隐藏尾声「长明」）
- **坏结局节点**: puzzle_fail_node_id

### 第二章「旧实验楼·三层」

- **章节 ID**: 2
- **总线索**: 4
- **谜题节点**: 关键词节点
- **谜题类型**: KEYWORD（文本关键词）
- **正确答案**: `萤石`
- **好结局节点**: puzzle_success_node_id（S 级解锁隐藏尾声「微光」）

---

## 结局评级算法

```java
int clueScore = (int) ((double)collectedCount / totalClues * 60);
int sanityScore = (playerState.getSanity() >= 80) ? 20 :
                  (playerState.getSanity() >= 50) ? 10 : 0;
int hintScore = Math.max(0, 20 - playerState.getHintCount() * 5);
int total = clueScore + sanityScore + hintScore;

// 仅 S 级真结局（好结局 + 总分 ≥ 85）才下发反转尾声
```

三个评分维度均按**当前章节**独立计算，跨章节不共享。
