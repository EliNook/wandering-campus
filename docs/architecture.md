# 技术架构

## 技术栈

### 前端

| 技术 | 版本 | 用途 |
|---|---|---|
| Next.js | 16.4.6 | App Router 全栈 React |
| React | 19.3.0 | UI 框架 |
| TypeScript | 5.x | 类型安全 |
| Tailwind CSS | 4.3.3 | 原子化样式（Turbopack 模式） |

### 后端

| 技术 | 版本 | 用途 |
|---|---|---|
| Spring Boot | 4.1.2 | 应用框架 |
| Java | 21 | 运行时 |
| Spring WebMVC | — | REST API |
| Spring Security | — | 无状态 JWT 认证 |
| Spring Data JPA | — | ORM 数据访问 |
| Spring Validation | — | 参数校验 |
| jjwt | 0.12.6 | HS384 JWT 签发/解析 |
| MySQL Connector/J | 9.1.0 | 数据库驱动 |
| springdoc-openapi | 3.1.1 | Swagger / OpenAPI 文档 |
| Lombok | — | 简化代码 |

### 数据 & AI

| 技术 | 版本 | 用途 |
|---|---|---|
| MySQL | 8.0 | 主数据库（9 张表） |
| Kimi (Moonshot AI) | kimi-k3 | 大模型 API（tool-use / function calling） |

---

## 整体架构

```
┌─────────────────────────────────────────────────────────────────┐
│  Next.js 16 (React 19)                                         │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌───────────────────┐ │
│  │ AuthPanel │ │ ChapterList│ │ NodeView │ │ NightWatcherChat  │ │
│  └─────┬────┘ └─────┬────┘ └─────┬────┘ └────────┬────────────┘ │
│        └────────────┴────────────┴───────────────┘              │
│                        │ REST + JWT                             │
└────────────────────────┼────────────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────────────┐
│  Spring Boot 4.1.2 (Tomcat 11)  localhost:8080                 │
│                                                                 │
│  ┌────────────┐   ┌────────────┐   ┌────────────┐             │
│  │ AuthService │   │ StoryService│   │ AiService   │ ◀───────┐ │
│  │   (BCrypt) │   │  (章节隔离) │   │  (Agent)    │          │ │
│  └─────┬──────┘   └─────┬──────┘   └─────┬──────┘          │ │
│        │                │                │                 │ │
│  ┌─────┴────────────────┴────────────────┴────────────┐    │ │
│  │               JPA Repositories                      │    │ │
│  └───────────────────────┬──────────────────────────────┘    │ │
│                          │                                    │ │
│  ┌───────────────────────┴──────────────────────────────┐    │ │
│  │  SecurityConfig (JwtAuthFilter → permitAll auth/**)   │    │ │
│  └───────────────────────────────────────────────────────┘    │ │
└────────────────────────┬──────────────────────────────────────┘
                         │
         ┌───────────────┼───────────────┐
         ▼               ▼               ▼
    ┌─────────┐    ┌─────────┐    ┌──────────────┐
    │ MySQL 8 │    │ Kimi API│    │  PlayerState │
    │ (9 表)  │    │ tool-use│    │ (sanity/ batt│
    │         │    │ + RAG   │    │  + hintCount)│
    └─────────┘    └─────────┘    └──────────────┘
```

---

## 模块划分

### 后端模块（`wandering-campus-backend/src/main/java/com/gzus/wandering_campus/`）

```
entity/       # JPA 实体（9 个）
  Account, Chapter, StoryNode, StoryChoice,
  Clue, AccountClue, PlayerState, SaveSlot, Images

repository/   # Spring Data JPA 仓储（9 个）

dto/          # 请求/响应 DTO
  RegisterRequest, LoginRequest, AiChatRequest, AiChatResponse,
  ChatMessage, ...

service/      # 业务逻辑
  AuthService     — JWT 签发、BCrypt 验密
  StoryService    — 剧情节点路由、章节隔离
  ClueService     — 线索收集与查询
  AiService       — ⭐ Agent 核心：Kimi tool-use 多轮调用
  StorySeeder     — 第一章播种数据（数字密码 37419）
  StorySeederCh2  — 第二章播种数据（关键词「萤石」）

web/          # REST Controller（5 个）
  AuthController  — /api/auth/**
  StoryController — /api/story/**
  ClueController  — /api/clues/**
  AiController    — /api/ai/**
  SaveController  — /api/saves/**

security/     # 认证配置
  JwtService       — jjwt 签发/解析
  JwtAuthFilter    — 拦截器，Bearer Token 验签
  SecurityConfig   — permitAll / 无状态 / BCrypt

config/       # 其他配置
  AppConfig        — RestClient Bean（Kimi HTTP 调用）
  ObjectMapperHolder — Jackson 单例（配置文件外也能用）
```

### 前端模块（`wandering-campus-frontend/`）

```
app/           # Next.js App Router
  layout.tsx   — 全局布局（夜间主题）
  page.tsx     — 根页面（路由到 AppShell）
  globals.css  — Tailwind 4 + 演出引擎样式层（3012 行，含 fake 3D 走廊/人物腿臂动画/6+ 场景物体/光色反馈）

components/    # React 组件（7 个）
  AppShell.tsx         — 登录后的主布局
  AuthPanel.tsx        — 登录/注册面板
  ChapterList.tsx      — 章节选择
  NodeView.tsx         — ⭐ 861 行：对话渲染 + 演出引擎状态机 + choice → 场景推断
  ClueBook.tsx         — 线索册
  NightWatcherChat.tsx — AI 守夜人对话
  SavePanel.tsx        — 存档管理

lib/           # 客户端工具
  api.ts      — fetch 封装（自动带 Bearer Token）
  auth.tsx    — 登录状态 Context
  story.ts    — 剧情 API 封装
  clue.ts     — 线索 API 封装
  ai.ts       — AI 对话 / 提示 API 封装
  save.ts     — 存档 API 封装
```

---

## 场景演出引擎（Scene Acting Engine）⭐ 前端核心

> 全部在 [NodeView.tsx](../wandering-campus-frontend/components/NodeView.tsx)（861 行）+ [globals.css](../wandering-campus-frontend/app/globals.css)（3012 行）实现，**零运行时依赖**，纯 React state + CSS transition/keyframes。

### 状态机

```
sceneActing:  idle → walking → arriving → fading → idle
```

| State | 触发 | 视觉效果 |
|---|---|---|
| `idle` | 初始/收尾 | 人物在中间(50%),无物体,对话显示 |
| `walking` | 点 choice 后立即 | 人物 CSS transition 1.5s(或 run_away=0.6s)滑到 targetX + 腿臂 0.42s(或 run_away=0.22s)摆动循环 |
| `arriving` | walkMs 到点 | 人物停止,执行 arriveKind 动作;targetX 位置物体触发 `.is-triggered` CSS 反馈 |
| `fading` | arriveMs 到点 | 黑幕 curtain opacity 过渡 360ms |
| `idle` | fading 到点 + `load(choose(choiceId))` | 重置所有 state,新节点淡入 |

### choice → TargetKind 推断（正则优先匹配）

| 优先级 | 规则 | 命中 kind | 目标位置 | arriveKind |
|---|---|---|---|---|
| 1 动作+物体 | 推.*门 → door, 拉.*抽屉 → drawer, 按.*电梯 → elevator, 实验台/绿光 → beaker, 登记册/翻开 → register, 照片 → photo, 书架 → bookshelf, 窗 → window | door/elevator 偏左 28%, 其余偏右 72% | door→push, drawer/register/beaker→bend, photo/bookshelf/window/elevator→reach |
| 2 物体名词 | 灯/台灯/亮着 → desk_lamp | 72%(右) | stand |
| 3 空间位置 | 楼梯/下楼/往.*楼下 → stairs | 28%(左) | bend(或 runAway 覆盖成 run_in_place) |
| 4 关键词 | 密码 → keypad, 萤石 → beaker | 28%(左) | reach / bend |
| 5 人物/影子 | 她/影子/对着.*说 → ghost | 58%(中偏右) | stand |
| 6 动作模式 | 环顾/四处/找找 → look_around, 转身/答不上来 → turn_back, 回走廊/回实验室 → walk | 原地 null / 中间 50% | look / turn / none |
| 7 兜底 | — | 50% | none |

> ⚠️ **beaker 误命中修复**: 早期 `/实验/` 会让"回实验室""离开实验室"也命中 beaker。修法:beaker 规则只保留具体实验元素关键词(实验台/烧杯/绿光/装置/矿石/草稿),把"回实验室"走 walk。

### runAway 跨 kind 覆盖

choice 文案里出现 **跑/狂奔/冲/往下跑/摸黑.*跑** 这类关键词时:**无论 kind 是什么**,演出都会:
- `walkMs` 压到 **600ms**(正常 1500ms)
- `arriveKind` 覆盖成 **run_in_place**(腿臂 0.22s 快速摆动,身体不前进)
- `isRunAway` state → 人物加 `.is-running` class + body 前倾 -2°

例如 "摸黑往楼下跑": kind=stairs + runAway=true → **楼梯物体 + 0.6s 狂奔到楼梯口 + 原地跑被困住**(复合语义,不是二选一)。

### 光色线索系统

choice 文案自动匹配光色 → `backGlow` state → door/desk_lamp 物体加 `glow-{color}` class:
- `绿光|绿莹莹` → **green**: 门缝漏翠绿竖条(6px + box-shadow 40px 外溢 + 2.4s 呼吸);推开后绿光大爆
- `暖光|亮着灯` → **warm**: 默认暖色,加浓
- `冷光|蓝.*光|白光` → **cold**: 蓝白光

> 例子:"推开那扇透着绿光的门" → 门没开时**右边就漏绿光竖条**,推开后绿光大爆从门缝里喷出来——不是门本身变绿,是门后面实验台烧杯的绿光透过门缝。

### CSS 渲染层（globals.css）

| 层 | 元素 | 关键 CSS |
|---|---|---|
| **Fake 3D 走廊** | `.vn-ceiling` / `.vn-wall-left/right` / `.vn-floor` / `.vn-end-wall` | 重复渐变横梁 + 梯形 clip-path 收束 + `perspective(600px) rotateX(45deg)` 透视地板 + 十字窗格暖光 |
| **人物(腿臂分开)** | 头 / 躯干 / 左手臂 / 右手臂 / 左腿 / 右腿 各自独立 div + `.vn-character-shadow` | 走路:左腿 rotate 16°↔-16° 对侧摆动,手臂同理,整体 `.vn-body-bounce` 上下 2px,影子同步 scale |
| **门** | `.vn-door` + `.vn-door.glow-{color}::after`(门缝漏光) | 没开时 6px 门缝光条,推开时 `perspective rotateY(-82deg)` + 光爆 radial-gradient |
| **灯(桌上)** | `.vn-desk-lamp` base/rod/shade/bulb | 灯泡 radial-gradient + flicker 3.5s 呼吸;glow 颜色覆盖 bulb box-shadow;is-triggered 触发 burst 0.7s 放大 |
| **实验台烧杯** | `.vn-beaker` | 玻璃容器 + 绿光液体 + 气泡浮动 |
| **楼梯** | `.vn-stairs` ×4 | 透视台阶 + 向下收缩 |
| **密码门** | `.vn-keypad` | 屏幕 + 3×4 按键 |
| **抽屉** | `.vn-drawer` | 触发时 translateY 24px 拉出 |
| **翻页登记册** | `.vn-register` | 左页 rotateY -120°,右页 rotateY 120° |
| **黑幕过渡** | `.vn-curtain` | opacity 0→1 360ms transition |

---

## 章节隔离架构

**关键设计**：所有查询都带 `chapterId` 过滤，避免多章节互相污染。

```java
// ✅ 好：按章节过滤
List<Clue> clues = clueRepository.findByChapterIdOrderByOrderIndexAsc(chapterId);
long collectedCount = accountClueRepository
    .findByAccountIdAndClueChapterId(accountId, chapterId).size();

// ❌ 坏（早期 bug）：查全表
long collectedCount = accountClueRepository.findByAccountId(accountId).size();
// 章节 1 的 5 条 + 章节 2 的 4 条 = 9 条，章节 1 永远拿不到 S 级
```

PlayerState 在进入章节时重置，也按章节独立。
