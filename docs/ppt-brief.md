# 《夜巡校园》PPT 制作简报

> 给 WorkBuddy / 任何 PPT 制作 Agent 的结构化输入。
> 目标：10 分钟课程设计答辩，约 12-15 张 slides。

---

## 项目一句话简介

**《夜巡校园》是一款 AI 辅助开发的互动叙事视觉小说 Web 应用。玩家扮演校园夜巡人，在两座闹鬼旧建筑中收集线索、解密码谜题，并由大模型驱动的 AI 守夜人 NPC 自主调用工具查询玩家线索库进行对话。**

---

## Slide 大纲（15 张）

### Slide 1：封面
- **标题**：夜巡校园 — AI 辅助开发的互动叙事视觉小说
- **副标题**：广软 AI 辅助应用开发 · 课程设计
- **学生信息**：2620148141 · 李嘉骏
- **背景图**：登录页深色主题（月相 logo + slogan "十点以后，不要回头看四楼的灯"）
- **配色**：深黑 (#0d0d0d) + 琥珀金 (#d4a853) 点缀

---

### Slide 2：功能一览（一句话介绍 + 核心功能）
**标题**：这是什么？
- 互动叙事视觉小说（选择驱动剧情分支）
- 两章完整剧情：旧图书馆·四楼 / 旧实验楼·三层
- 线索收集 + 密码谜题 + 结局评级（S/A/B/C 四档）
- AI 守夜人：可对话、可求提示、可自主查玩家线索库

**左侧放章节列表页截图**，右侧放 bullet points。

---

### Slide 3：技术栈
**标题**：用了什么？
分三栏：

| 层级 | 技术 | 版本 |
|---|---|---|
| 前端 | Next.js + React + TypeScript + Tailwind | 16 / 19 / 5 / 4 |
| 后端 | Spring Boot + JPA + JWT + jjwt | 4.1.2 / 21 / — / 0.12 |
| 数据 | MySQL + Kimi 大模型 | 8.0 / kimi-k3 |

**底部**：零前端运行时动画库（纯 CSS）、9 个 JUnit 测试、136 文件 / 19,475 行代码。

---

### Slide 4：架构
**标题**：怎么拼起来的？
放系统架构图（文字版即可）：
```
  浏览器(Next.js 16)
    ↕ fetch / Bearer JWT
  Spring Boot 4  (localhost:8080)
    ↕ JPA
  MySQL 8.0  (wandering_campus)
  
  AI 对话：Kimi kimi-k3 ←→ 后端 AiService(ReAct + tool_calls)
```

左侧前端模块清单（7 组件 + 6 lib），右侧后端模块清单（9 entity / 9 repository / 5 controller / service）。

---

### Slide 5：核心亮点 ① — 场景演出引擎 ⭐
**标题**：不是文字打字机，是画面里的东西真的在动
**关键数据**：
- NodeView.tsx **861 行**（状态机 + 15 种 TargetKind 推断）
- globals.css **3012 行**（fake 3D 走廊 + 腿臂分开动画 + 6+ 场景物体）
- 零运行时依赖（纯 React state + CSS transition/keyframes）

**状态机图**：`idle → walking → arriving → fading → idle`

**放演出中走廊截图** —— 有人物剪影、透视地板、十字窗暖光。

---

### Slide 6：核心亮点 ① — 演出细节
**标题**：从 choice 文案自动推断，后端零配置

4 个具体例子（放 4 张小图或表格）：

| choice 文案 | 推断结果 | 视觉 |
|---|---|---|
| 「拉开桌下的抽屉」 | drawer + bend | 人物走过去 + **躯干前倾 28°** + 抽屉拉出 |
| 「环顾阅览室四周」 | look_around | **原地不走** + 头左右摆 -14°↔14° |
| 「推开透着绿光的门」 | door + green glow | 门缝漏绿光 + 推开后**绿光大爆** |
| 「摸着黑往楼下跑」 | stairs + runAway | **0.6s 狂奔** + 楼梯 + 原地跑被困住 |

**关键设计**：正则优先级（动作动词 > 物体名词 > 空间位置），runAway 跨 kind 覆盖。

---

### Slide 7：核心亮点 ① — 光色线索系统
**标题**：门缝里那道绿光，从 choice 文案里来
- 从 choice 匹配 `/绿光|绿莹莹/` → `backGlow=green`
- door/desk_lamp 自动加 `glow-green` class
- 没开门时门缝就漏 6px 绿光竖条 + box-shadow 外溢 40px + 2.4s 呼吸
- 推开后 perspective rotateY(-82deg) 翻开 + radial-gradient 绿光大爆

**放对比图**：左边"透着绿光"、中间"亮着暖光"、右边"冷光照脸"。

---

### Slide 8：核心亮点 ② — AI Agent（Function Calling）
**标题**：AI 不是被动接 prompt，是主动查玩家线索库
**Before**：全量塞线索进 prompt → token 浪费 + AI 瞎编
**After**：Kimi 返回 `tool_calls` → 后端执行 `query_collected_clues` 查 DB → 追加对话 → 再调 Kimi

**ReAct 多轮循环**（max 3 轮防死循环）：
```
玩家: "那个数字 3 是什么意思"
  ↓
Kimi: { tool_calls: [{ name: "query_collected_clues", args: { chapter: 1 } }] }
  ↓
后端: 查 account_clue JOIN clue → 返回"守住它，下一个就不用怕黑了"
  ↓
Kimi: "数字 3 是台灯的编号...（精准回复）"
```

**放 AI 守夜人对话框截图**。

---

### Slide 9：核心亮点 ③ — 结局评级系统
**标题**：S/A/B/C 四档结局，三个维度算分
```
总分 100 = 线索收集度 × 60 + 精神值 × 20 + 提示次数 × 20
```
- S 级(≥85)：好结局节点 + 真反转尾声
- A 级(70-84)：好结局
- B 级(50-69)：普通结局
- C 级(<50)：坏结局

**放章节数据 Seed 截图或数据库表截图**。

---

### Slide 10：Lab 知识点覆盖
**标题**：15 Lab 覆盖情况
表格：

| 类别 | Lab | 覆盖? |
|---|---|---|
| ✅ 深度覆盖 (6) | lab1 导论 / lab7 Next.js 前端 / lab9 Spring Boot 全栈 / lab10 OpenSpec / lab11 图片管理 / lab12 联调 | 核心技术栈 |
| 🟡 换栈覆盖 (3) | lab6 Flask → Spring Boot REST / lab13 测试(JUnit) / lab15 Agent(Python→Java) | 思想一致 |
| ❌ 未覆盖 (2) | lab5 Python+Tkinter / lab14 Playwright e2e | 技术栈选择 |

---

### Slide 11：代码质量
**标题**：数字说话
| 指标 | 值 |
|---|---|
| 仓库 | github.com/EliNook/wandering-campus |
| 文件 | **136** |
| 代码行 | **19,475** |
| Spring Boot commit | 2 |
| JUnit 测试 | **9 个测试类** |
| Swagger / OpenAPI | ✅ |
| gitignore | 挡 .env / node_modules / target |

---

### Slide 12：踩过的坑
**标题**：血泪经验（展示你真做了）
1. **beaker 误命中**：早期 `/实验/` 让"回实验室"也触发实验台演出 → 修法：beaker 规则只保留具体实验元素关键词
2. **MySQL 服务权限**：Start-Service MySQL80 需要管理员 PowerShell → 换 Start-Process net start -Verb RunAs
3. **Kimi tool_use 三坑**：顶层需要 `"type":"function"` / 嵌套 name/description/parameters / properties 必须是 object 不能写 prop 级 required
4. **CSS 场景 collapse**：子元素全 absolute 导致父元素 h:0 → 给 .vn-scene 显式 width:100vw; height:100vh

---

### Slide 13：未来可扩展
**标题**：还有哪些没做？
- 前端 Vitest 单元测试（lab13 前端部分）
- Playwright e2e 验收测试（lab14）
- 更多场景物体（走廊的画、书架、窗户投影）
- 后端给 choice 配显式 `targetX`（从正则推断 → 精确控制）
- 多语言（i18n）
- PWA / 离线存档

---

### Slide 14：致谢
**标题**：谢谢
- 广软 AI 辅助应用开发课程
- Trae IDE（AI 辅助编码）
- 团队成员（如果有）

---

### Slide 15：Q&A
**标题**：问答环节
- 左侧放二维码（github.com/EliNook/wandering-campus）
- 右侧放测试账号：testrunner / nightwatch123
- 底部：localhost:3000（前端）/ localhost:8080（后端 Swagger）

---

## 视觉风格

| 项 | 值 |
|---|---|
| 主色 | 深黑 #0d0d0d |
| 点缀色 | 琥珀金 #d4a853 |
| 辅助色 | 深灰 #1a1a1a / #333333 |
| 字体 | 中文：思源黑体 / 微软雅黑；英文：SF Mono / Consolas（代码区） |
| 风格 | 暗色、低饱和、叙事感、克制 |
| 图片来源 | 课程设计 frontend/public 下的 gallery 图片 + 演示时的浏览器截图 |

---

## 图片清单（需要准备）

| 图片 | 来源 | 用途 |
|---|---|---|
| 登录页 | playwright 截图 01 | Slide 1 封面背景 |
| 章节列表 | playwright 截图 02 | Slide 2 |
| 对话场景 + 走廊 | playwright 截图 03 | Slide 5 |
| 演出中(抽屉/bend) | playwright 截图 04 | Slide 6 |
| 演出中(绿光门) | playwright 截图 05 | Slide 7 |
| AI 守夜人对话框 | playwright 截图 06 | Slide 8 |
| Swagger UI | playwright 截图 07 | Slide 4 技术栈 |
| GitHub 仓库首页 | playwright 截图 08 | Slide 11 |
| 数据库表截图 | 可选 | Slide 9 |

---

## 演讲时间分配

| Slide | 时长 | 要点 |
|---|---|---|
| 1 封面 | 20s | 报菜名 |
| 2 功能 | 40s | 两章 + AI + 结局 |
| 3 技术栈 | 30s | 表格一笔带过 |
| 4 架构 | 40s | 图说话 |
| **5 演出引擎** | **60s** | **核心亮点**：861+3012 行，零依赖 |
| **6 演出细节** | **60s** | **重点**：4 个例子 |
| **7 光色线索** | **40s** | **重点**：门缝绿光自动推断 |
| 8 AI Agent | 60s | tool_calls 多轮循环 |
| 9 结局评级 | 30s | 公式 + S/A/B/C |
| 10 Lab 覆盖 | 30s | 表格 |
| 11 代码质量 | 20s | 数字 |
| 12 踩坑 | 40s | 展示经验 |
| 13 未来 | 20s | 谦虚 |
| 14 致谢 | 10s | — |
| 15 Q&A | 自由 | 二维码 |
| **合计** | **~10min** | — |
