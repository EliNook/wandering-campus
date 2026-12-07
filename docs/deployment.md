# 部署指南

## 获取源码

```bash
git clone https://github.com/EliNook/wandering-campus.git
cd wandering-campus
```

## 本地开发

### 环境要求

- Java **21**
- Node.js **≥ 20**
- Maven **≥ 3.8**（或直接用项目自带的 `mvnw`）
- MySQL **8.0**

### 数据库初始化

```bash
mysql -u root -p
CREATE DATABASE wandering_campus DEFAULT CHARACTER SET utf8mb4;
USE wandering_campus;

# 表结构 + 剧情数据
SOURCE wandering-campus-backend/src/main/resources/schema.sql;
SOURCE wandering-campus-backend/src/main/resources/data.sql;
```

### 后端启动

```bash
cd wandering-campus-backend

# 准备 .env（必须，否则 Kimi API Key 缺失）
cp .env.example .env
# 编辑 .env 填入 KIMI_API_KEY=sk-xxxx

# ⚠️ 关键：PowerShell 必须在同一 shell 内加载 .env 再启动，否则子进程拿不到
Get-Content .env | Where-Object { $_ -match '^\s*[^#].*=' } | ForEach-Object {
    $k,$v = $_ -split '=',2
    Set-Item -Path "Env:$($k.Trim())" -Value $v.Trim()
}

# 编译并运行
mvn spring-boot:run
# 或：.\mvnw.cmd spring-boot:run
#
# 看到 "Tomcat started on port 8080" 即成功
# http://localhost:8080/api/auth/login → 400(参数校验) 或 401(Token 缺失) 都是正常的
```

### 前端启动

```bash
cd wandering-campus-frontend

# 安装依赖
npm install

# 开发模式
npm run dev
# http://localhost:3000
```

### 冒烟测试

```bash
# 注册
curl -X POST http://localhost:8080/api/auth/register ^
  -H "Content-Type: application/json" ^
  -d "{\"identifier\":\"test\",\"password\":\"test1234\"}"

# 登录
curl -X POST http://localhost:8080/api/auth/login ^
  -H "Content-Type: application/json" ^
  -d "{\"identifier\":\"test\",\"password\":\"test1234\"}"
# 返回 {"token":"eyJ...", "user": {...}}

# 进章节（带上 token）
curl http://localhost:8080/api/story/chapters ^
  -H "Authorization: Bearer <TOKEN>"
# 返回 [{"id":1,"title":"旧图书馆·四楼",...}]
```

---

## Railway 部署（已验证 ✅）

### 后端

Railway 支持直接检测 Spring Boot 项目。

1. **新建 Project → Deploy from GitHub**，选 `wandering-campus-backend` 目录
2. **Service 设置**：
   - Root Directory: `wandering-campus-backend`
   - Build Command: `mvn -B clean package -DskipTests`
   - Start Command: `java -jar target/wandering-campus-backend-0.0.1-SNAPSHOT.jar`
   - Environment: `PORT`（Railway 会注入，Spring Boot 需从环境变量读）
   
3. **环境变量**（在 Railway Variables 里配）：
   | Key | Value | 说明 |
   |---|---|---|
   | `KIMI_API_KEY` | `sk-...` | Moonshot API Key |
   | `JWT_SECRET` | 随机长字符串 | 至少 32 字节 |
   | `DB_HOST` | Railway MySQL 插件提供 | 详见下方 |
   | `DB_USERNAME` | Railway MySQL 提供 | |
   | `DB_PASSWORD` | Railway MySQL 提供 | |
   | `DB_NAME` | `wandering_campus` | |

4. **MySQL 数据库**：在同一 Project 里 → **Add Plugin → MySQL**，Railway 会自动注入 `MYSQL_URL` 等变量。启动后**手动执行一次** schema.sql + data.sql。

5. **Spring Boot 适配**：`application.properties` 里把 datasource 改成读环境变量：
   ```properties
   spring.datasource.url=jdbc:mysql://${DB_HOST}:${DB_PORT:3306}/${DB_NAME}?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai&characterEncoding=utf8
   spring.datasource.username=${DB_USERNAME}
   spring.datasource.password=${DB_PASSWORD}
   jwt.secret=${JWT_SECRET}
   kimi.api.key=${KIMI_API_KEY}
   ```

### 前端

Next.js 16 可以直接部署到 Vercel（最简单）或 Railway。

**Vercel 方式**：
1. Import 仓库 → 选 `wandering-campus-frontend` 目录
2. 环境变量：
   | Key | Value |
   |---|---|
   | `NEXT_PUBLIC_API_BASE_URL` | `https://你的后端 railway 域名/api` |

3. Next.js 构建时会自动用这个 URL 替代前端硬编码的 `http://localhost:8080`。

**前端 CORS**：后端 `@CrossOrigin` 或 `WebMvcConfigurer` 里加上允许的前端域名（Vercel 给的 `*.vercel.app`）。

---

## 常见部署坑

| 坑 | 症状 | 解法 |
|---|---|---|
| PowerShell 环境变量不传递 | 后端日志 KIMI_API_KEY 为空，AI 接口全 500 | 必须在**同一 shell 命令**内先 Set-Item 再启动 mvn，不能分两次调用 |
| Railway 端口 | Spring Boot 监听 8080 但 Railway 分配随机端口 | `server.port=${PORT:8080}` 从环境变量读 |
| CORS | 前端浏览器调 API 被 Block | 后端 WebMvcConfigurer 加 `registry.addMapping("/**").allowedOrigins(...)` |
| MySQL 远程连接 | `Communications link failure` | 允许公网访问 + 用 Railway 提供的 `DB_HOST`（不是 `localhost`） |
| Railway JWT secret 每次重启变 | 每次重启旧 token 全失效 | 把 `JWT_SECRET` 设成固定的环境变量值，不要从 .env 读 |
| Node 版本太低 | Next.js 16 报 `ERR_MODULE_NOT_FOUND` | Railway/Vercel 上指定 Node 22：`engines.node: ">=20"` |
