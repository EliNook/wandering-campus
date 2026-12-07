# 夜巡校园 · 项目文档

> 广软课程设计 C1 校园怪谈选题 —— Web 视觉小说

## 项目简介

《夜巡校园》是一款基于 Web 的互动叙事视觉小说。玩家扮演"校园夜巡人"，在两座闹鬼的旧建筑里收集线索、解密码谜题，并与一位由大模型驱动的 AI 守夜人 NPC 对话获取提示。系统内置 **function calling Agent**：AI 能自主调用工具查询玩家已收集的线索库，生成精准的语境化回复，而非被动接收全量 prompt。

### 三大技术亮点

1. **场景演出引擎（Scene Acting Engine）**——前端根据 choice 文案推断目标物体（门/灯/登记册/抽屉/实验台/书架/楼梯/密码门/影子 15 种 TargetKind），驱动人物真走路（腿臂独立摆动 + 狂奔加速 + 7 种 arrive 动作：弯腰/伸手/推门/原地摆头/180° 转身/原地跑），配合 Fake 3D 透视走廊、门缝漏光、物体触发反馈（门翻开、灯爆亮、抽屉拉出、翻页）、黑幕渐入过渡。**全部 CSS，零运行时依赖**，核心代码 861 行（NodeView）+ 3012 行（globals.css）。
2. **Function Calling Agent**——Kimi kimi-k3 多轮 ReAct，后端执行 `query_collected_clues` 查 DB 把线索注入 prompt，解决全量塞线索 token 浪费 + AI 瞎编问题。
3. **光色线索系统**——从 choice 文案（"透着绿光""亮着暖光"）自动提取 green / warm / cold，门/灯/实验台等物体根据光色动态渲染门缝漏光、推开后光爆颜色。

### 两章剧情

| 章节 | 场景 | 谜题类型 | 密码/关键词 | 线索数 | 黑暗反转（仅 S 级揭示） |
|---|---|---|---|---|---|
| 第一章「旧图书馆·四楼」 | 20 年前坠楼女生林晚的调查 | 数字密码 | **37419** | 5 | 林晚是上一任守夜人，在面试接替者 |
| 第二章「旧实验楼·三层」 | 失踪的化学社学长 | 关键词 | **萤石** | 4 | 矿石借活人的光，学长被困在发光矿石里 |

### 结局评级

总分 100 = 线索收集度 × 60 + 精神值 × 20 + 提示次数 × 20

- **S 级**（≥85）：真结局，解锁隐藏尾声
- **A 级**（70-84）：好结局
- **B 级**（50-69）：普通结局
- **C 级**（<50）：坏结局

精神值 / 电量归零按当前章节独立处理，互不影响。

---

## 文档索引

| 文档 | 内容 |
|---|---|
| [architecture.md](architecture.md) | 技术栈、整体架构图、模块划分、代码结构 |
| [database.md](database.md) | 9 张数据库表结构、字段说明、主外键关系 |
| [api.md](api.md) | 完整 REST API 列表（认证 / 剧情 / 线索 / AI / 存档） |
| [ai-agent.md](ai-agent.md) | **重点**：Kimi tool-use Agent / RAG 实现细节、工具定义、多轮循环流程、踩坑记录 |
| [deployment.md](deployment.md) | 本地启动、Railway 部署、环境变量配置 |

---

## 快速启动

### 克隆仓库

```bash
git clone https://github.com/EliNook/wandering-campus.git
cd wandering-campus
```

### 本地运行

```bash
# 1. MySQL 初始化
mysql -u root -p < wandering-campus-backend/src/main/resources/schema.sql
mysql -u root -p wandering_campus < wandering-campus-backend/src/main/resources/data.sql

# 2. 后端
cd wandering-campus-backend
cp .env.example .env   # 填入 KIMI_API_KEY
mvn spring-boot:run    # http://localhost:8080

# 3. 前端
cd wandering-campus-frontend
npm install
npm run dev            # http://localhost:3000
```

详见 [deployment.md](deployment.md)。
