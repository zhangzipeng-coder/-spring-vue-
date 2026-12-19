# 拾光优选 · 基于 Spring Boot + Vue 的商品推荐系统

一个可解释、可运营的电商推荐系统：Spring Boot 3 + MyBatis-Plus + MySQL 8 后端，Vue 3 + Vite + Pinia 前端，覆盖商品交易闭环、四路召回推荐引擎、离线评测、可解释推荐理由、AI 智能客服（RAG + 受控工具调用 + SSE 流式输出）、知识库版本管理、工单与运营后台。

> 完整需求基线见根目录 `功能需求文档.md`；逐条需求与代码/页面的对照见 `docs/需求对照说明.md`。仓库不包含任何真实数据库密码、AI 密钥或个人信息，演示数据均为虚构。

## 1. 技术栈与目录结构

- 后端：Java 17、Spring Boot 3.3.5、Spring Security + JJWT、MyBatis-Plus 3.5.9、Caffeine、springdoc-openapi、MySQL 8
- 前端：Vue 3.5、Vue Router 4、Pinia 2、Axios、Vite 5
- 算法：ItemCF + 内容相似 + 偏好画像 + 时效热度四路召回，阶段自适应权重分摊、多样性重排、新品探索位、理由映射；离线评测 5 种算法（POPULAR / ITEMCF / CONTENT / HYBRID / HYBRID_RERANK）
- AI：硅基流动 OpenAI 兼容 API（`Qwen/Qwen2.5-7B-Instruct` 对话、`BAAI/bge-m3` 1024 维嵌入），关键词 + 向量 RRF 融合、引用解析、6 个受控业务工具、会话摘要

```
├─ backend/                         Spring Boot 后端
│  ├─ src/main/java/com/shiguang/mall/
│  │  ├─ controller/                REST 接口（用户端 / 管理端 / AI / 文件）
│  │  ├─ service/                   业务服务、推荐计算、AI/RAG/知识库、工单、演示数据
│  │  ├─ recommend/                 推荐纯函数核心（RecEngine / FeatureEngine / RecSignals / EvalMetrics）
│  │  ├─ ai/                        AI 客户端、RAG、分块、PII 脱敏、向量索引、SSE
│  │  ├─ mapper/ entity/ config/ common/ dto/
│  │  └─ MallApplication.java
│  ├─ src/main/resources/
│  │  ├─ application.yml            全部配置均可用环境变量覆盖
│  │  ├─ db/schema.sql              26 张表（无物理外键，幂等）
│  │  ├─ db/data.sql                推荐配置 v1（幂等）
│  │  ├─ db/reset-demo.sql          演示数据重置脚本（清空全部表并重建 rec_config v1）
│  │  └─ seed-uploads/              内置商品占位 SVG 图
│  └─ src/test/java/                推荐算法与 AI 纯函数单元测试（40 个用例）
├─ frontend/                        Vue 3 前端
│  ├─ src/views/user/               用户端页面（首页/商品/详情/购物车/结算/订单/账户/AI 客服/工单）
│  ├─ src/views/admin/              管理端页面（看板/用户/分类/商品/订单/评价/推荐运营/知识库/AI 工单/AI 质量/任务中心）
│  ├─ src/components/ layouts/ stores/ api/ utils/ styles/
│  ├─ vite.config.js                开发代理 /api、/uploads → http://localhost:8080
│  └─ package.json
├─ database/
│  ├─ init.sql                      建库 + 26 张表 + 推荐配置 v1（可直接执行）
│  └─ reset_demo.sql                手动重置演示数据（等同后端 db/reset-demo.sql）
├─ docs/需求对照说明.md              FR 编号 → 代码/页面/验证说明
├─ ui-design/                       原始纯前端设计稿（仅样式、图标与占位图参考）
├─ 功能需求文档.md                  需求基线
└─ README.md
```

## 2. 环境要求

| 组件 | 版本建议 | 说明 |
|---|---|---|
| JDK | 17 | 后端编译与运行 |
| Maven | 3.9+ | 构建与测试 |
| MySQL | 8.0+（字符集 `utf8mb4`） | 需支持 `FULLTEXT ... WITH PARSER ngram`（8.0 默认支持） |
| Node.js / npm | Node 18+（已验证 22.22） | 前端开发与构建 |
| 硅基流动 API Key | 可选 | 未配置时除 AI 对话/知识库发布/商品资料同步外均可正常演示 |

## 3. 配置项（环境变量清单）

所有配置集中在 `backend/src/main/resources/application.yml`，均支持环境变量覆盖；**请勿把真实密码、密钥写入任何提交到仓库的文件**。

| 环境变量 | 默认值 | 说明 |
|---|---|---|
| `APP_PORT` | `8080` | 后端 HTTP 端口 |
| `DB_URL` | `jdbc:mysql://localhost:3306/mall_recommend?...` | JDBC 连接串（库名可自定义） |
| `DB_USERNAME` | `root` | 数据库账号；生产/演示环境建议使用仅含 `SELECT/INSERT/UPDATE/DELETE` 的应用账号 |
| `DB_PASSWORD` | **无默认值，必须设置** | 数据库密码，通过环境变量或本地忽略配置注入 |
| `FRONTEND_ORIGIN` | `http://localhost:5173` | 允许跨域的前端来源，多个用逗号分隔 |
| `APP_PUBLIC_BASE_URL` | `http://localhost:8080` | 上传文件 URL 拼接用的公网地址 |
| `APP_UPLOAD_DIR` | `./uploads` | 运行期上传目录（相对后端启动目录） |
| `JWT_SECRET` | 开发用占位值 | JWT 签名密钥；生产请改为足够长的随机值 |
| `JWT_EXPIRE_SECONDS` | `86400` | 令牌有效期（秒） |
| `ADMIN_INIT_PASSWORD` | `Admin@123456` | 初始化管理员密码，部署时应单独设置并首次登录后修改 |
| `DEMO_DATA_ENABLED` | `true` | 是否在数据库无用户时自动生成演示数据 |
| `DEMO_RESET` | `false` | **仅演示环境**：设为 `true` 时启动会清空全部业务表并重建演示数据（见 5.1） |
| `SILICONFLOW_API_KEY` | 空 | AI 服务密钥；为空时 AI 功能返回/记录 `AI_NOT_CONFIGURED` |
| `AI_BASE_URL` | `https://api.siliconflow.cn/v1` | OpenAI 兼容 API 地址 |
| `AI_CHAT_MODEL` | `Qwen/Qwen2.5-7B-Instruct` | 流式对话模型 |
| `AI_EMBEDDING_MODEL` | `BAAI/bge-m3` | 嵌入模型（维度固定 1024） |

可选：在 `backend/` 下新建被 `.gitignore` 忽略的 `application-local.yml` 保存本地私有配置，但不要提交。

## 4. 启动步骤

### 4.1 初始化数据库

```bash
# 方式 A（推荐）：直接执行幂等初始化脚本（建库 + 26 张表 + rec_config v1）
mysql -u root -p < database/init.sql
```

也可以只手动创建数据库 `mall_recommend`（`utf8mb4` / `utf8mb4_0900_ai_ci`），后端启动时会自动执行 `db/schema.sql` 与 `db/data.sql`（均为幂等脚本）。按附录 B 建议，运行期可创建仅授予 `SELECT, INSERT, UPDATE, DELETE` 的应用账号（示例注释见 `database/init.sql` 末尾）。

### 4.2 启动后端

Linux / macOS：

```bash
export DB_PASSWORD='<你的数据库密码>'
# 可选：export DB_USERNAME='mall_app'
export JWT_SECRET='<足够长的随机字符串>'
# 可选：export SILICONFLOW_API_KEY='<你的 AI 密钥>'

cd backend
mvn -DskipTests package
java -Dfile.encoding=UTF-8 -jar target/mall-recommend-1.0.0.jar
```

Windows PowerShell：

```powershell
$env:DB_PASSWORD = '<你的数据库密码>'
$env:JWT_SECRET = '<足够长的随机字符串>'
cd backend
mvn -DskipTests package
java -Dfile.encoding=UTF-8 -jar target/mall-recommend-1.0.0.jar
```

首次启动（`sys_user` 为空）会自动生成演示数据（32 个用户、8 个一级分类 + 16 个二级分类、70 个商品、约 1.1 万条行为、16 笔全状态订单与评价、曝光/点踩、6 篇知识库草稿），并在应用就绪后自动异步触发 `REC_STAT`、`REC_SIMILARITY`、`REC_PROFILE_FULL`、`REC_EVAL` 四个推荐任务（约数秒完成）。启动日志出现“演示数据初始化完成”与任务成功记录后即可使用。

- 健康检查：`GET http://localhost:8080/api/v1/products?page=1&size=1`
- 接口文档（Swagger UI）：`http://localhost:8080/swagger-ui.html`

### 4.3 启动前端

```bash
cd frontend
npm install
npm run dev
```

访问 `http://localhost:5173`。开发服务器将 `/api`、`/uploads` 代理到 `http://localhost:8080`（代理会移除 Origin 头，因此用 `localhost` 或 `127.0.0.1` 访问均可避免本地 CORS 问题）。

生产构建与部署：

```bash
cd frontend
npm run build        # 产物输出到 frontend/dist
```

前端请求使用同源相对路径 `/api/v1`，推荐用 Nginx 托管 `dist` 并将 `/api`、`/uploads` 反向代理到后端 8080；如前后端跨域部署，需配置后端 `FRONTEND_ORIGIN` 并相应调整前端请求基地址。上传目录（默认 `backend/uploads`）与数据库需使用持久化存储。

## 5. 演示账号与演示数据

| 角色 | 账号 | 密码 | 说明 |
|---|---|---|---|
| 管理员 | `admin` | `Admin@123456`（可用 `ADMIN_INIT_PASSWORD` 覆盖） | 仅能访问后台与管理接口 |
| 普通用户 | `demo01` ~ `demo32` | `Demo@123456` | 其中 `demo01` 为小满同学；各用户行为丰富度不同，覆盖冷启动/稀疏/成熟阶段 |

登录页提供快捷登录按钮；所有数据为虚构演示数据，模拟支付不调用真实支付接口。

### 5.1 一键重建演示数据（仅演示环境）

方式 A（推荐，一条命令）：启动后端时带上 `DEMO_RESET=true`，应用会执行 `db/reset-demo.sql` 清空全部业务表、按当前时刻重新生成最近 45 天的演示数据，并自动触发 4 个推荐任务与离线评测：

```bash
# Linux / macOS
cd backend
DB_PASSWORD='<你的数据库密码>' DEMO_RESET=true java -Dfile.encoding=UTF-8 -jar target/mall-recommend-1.0.0.jar
```

```powershell
# Windows PowerShell
cd backend
$env:DB_PASSWORD = '<你的数据库密码>'; $env:DEMO_RESET = 'true'
java -Dfile.encoding=UTF-8 -jar target/mall-recommend-1.0.0.jar
```

> 该变量仅用于演示环境；重建完成后请去掉 `DEMO_RESET`（否则每次重启都会清空并重建）。会清空用户、订单、评价、知识库、AI 会话、工单、任务日志等全部表。

方式 B（手动）：`mysql -u root -p < database/reset_demo.sql` 后重启后端（去掉 `DEMO_RESET` 或保持 false），启动时会自动重新生成演示数据与推荐任务。

商品资料知识库同步（`KB_PRODUCT_SYNC`）需要配置 `SILICONFLOW_API_KEY`，可在“知识库管理”页点击“商品资料同步”手动触发或等待每日 04:00 定时任务；未配置密钥时任务会以 `AI_NOT_CONFIGURED` 失败且不影响其他功能。

## 6. 功能与页面入口

用户端（`/`）：

- `/` 首页：游客展示热销榜与新品，登录用户展示“为你推荐”（四路召回 + 理由标签 + 换一批 + 不感兴趣 + 可见曝光上报）
- `/products`、`/products/:id` 商品列表/详情：分类、关键词、价格排序、相似推荐、评价展示、加购/收藏
- `/cart`、`/checkout`、`/orders`、`/orders/:id` 购物车、结算、订单列表与详情（模拟支付、取消、确认收货、评价）
- `/account/*` 个人资料与偏好、收货地址、我的收藏、我的评价、我的工单与工单详情
- `/assistant` AI 智能客服：会话管理、SSE 流式回答、引用与商品卡片、工具调用轨迹、停止/重新生成、点赞点踩、转人工留言与工单草稿确认

管理后台（`/admin`，仅 `ADMIN`）：

- `/admin` 经营概览、`/admin/users` 用户管理、`/admin/categories` 分类管理、`/admin/products` 商品管理、`/admin/orders` 订单管理、`/admin/reviews` 评价管理
- `/admin/recommend` 推荐运营：在线指标与趋势、阶段权重与通用参数编辑（前端与后端双重校验）、配置版本发布/回滚、推荐任务触发、离线评测报告与批次对比
- `/admin/ai/knowledge` 知识库管理：文档筛选与分页、新建/编辑草稿、分块预览、版本发布与回滚、版本详情、归档、商品资料同步
- `/admin/ai/tickets` AI 工单管理：状态/类型/来源/关键词筛选、工单对话线程、快捷回复、关闭工单
- `/admin/ai/quality` AI 质量评测：AI 运营指标、回答方式分布、趋势、按 `DOWN/FALLBACK/FAILED` 筛选脱敏案例、一键转为知识库草稿
- `/admin/jobs` 任务中心：任务统计、手动触发推荐任务、按状态/类型筛选、结果与错误详情、失败重试、运行中自动刷新

## 7. 测试与验证

```bash
cd backend
mvn test          # 40 个纯函数单元测试，全部通过
```

测试覆盖（`backend/src/test/java/com/shiguang/mall/`）：

- `recommend/RecEngineTest`：阶段判定、四路归一化与缺失通道权重再分摊、PRODUCT_SIMILAR / CART_RELATED / AI_CHAT / HOME_FEED 过滤、多样性上限与连续类目限制、新品探索位、兜底、冷启动偏好与理由映射
- `recommend/FeatureEngineTest`：bigram、TF-IDF 余弦、内容相似度公式、ItemCF 余弦收缩公式与最小共现/TopK
- `recommend/RecSignalsTest`：时间衰减、行为有效性去重与窗口过滤、画像归一化、加权价格带、阶段划分
- `recommend/EvalMetricsTest`：Precision@K / Recall@K / NDCG@K / Coverage / Diversity
- `ai/PiiMaskerTest`、`ai/KbChunkerTest`、`ai/RagCitationTest`：PII 掩码、Markdown 分块与 80 字重叠、追问改写、关键词门槛、引用解析与越界计数

AI 真实上游连通性未在本交付环境验证：本机未提供 `SILICONFLOW_API_KEY`，已验证未配置密钥时 AI 流式/重新生成/知识库发布/商品资料同步返回或记录 `AI_NOT_CONFIGURED`，以及其余全部业务功能正常。配置有效密钥后，可在 AI 客服页验证流式问答与工具调用，在知识库管理页点击发布完成 `BAAI/bge-m3` 向量构建与商品资料同步。

## 8. 部署与安全注意事项

- 数据库：使用独立应用账号（仅 DML），不要使用 root 运行应用；`database/init.sql` 末尾提供授权示例。
- 密钥管理：`DB_PASSWORD`、`JWT_SECRET`、`SILICONFLOW_API_KEY`、`ADMIN_INIT_PASSWORD` 全部通过环境变量注入，不写入代码与仓库；首次部署后修改管理员密码。
- 上传：`APP_UPLOAD_DIR` 需可写并持久化；上传接口限制图片类型/大小与场景权限。
- 跨域与代理：生产环境推荐同源反向代理；若跨域，设置 `FRONTEND_ORIGIN` 并在网关启用 HTTPS。
- 日志：关键请求带 `traceId`（响应头 `X-Trace-Id`）；AI 与上游错误、任务失败原因均脱敏后记录，不输出密钥。
- 后台安全：管理接口统一要求 `ADMIN` 角色；普通用户访问 `/api/v1/admin/**` 返回 403；危险操作（删除、回滚、归档、关闭工单、隐藏评价等）均有二次确认。

## 9. 文档索引

- `功能需求文档.md`：需求基线（功能清单、数据模型、接口约定、验收清单、附录 B 演示数据要求）
- `docs/需求对照说明.md`：逐条 FR 需求与后端类/接口、前端页面、测试与验证情况对照
- `database/init.sql`、`database/reset_demo.sql`：数据库初始化与演示数据重置脚本
