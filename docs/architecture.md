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
  globals.css  — Tailwind 4 全局样式

components/    # React 组件（7 个）
  AppShell.tsx         — 登录后的主布局
  AuthPanel.tsx        — 登录/注册面板
  ChapterList.tsx      — 章节选择
  NodeView.tsx         — 剧情节点渲染 + 探索 + 谜题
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
