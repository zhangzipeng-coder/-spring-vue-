# 拾光优选 · 商品推荐系统 UI 设计稿

基于 SpringBoot + Vue 的商品推荐系统「UI 设计套件（Design Kit）」。全部页面均为可离线运行的纯前端设计稿（HTML + CSS + 原生 JS + 内联 SVG），无构建步骤、无 CDN、无外部字体、无网络图片、无第三方框架。

- **品牌名**：拾光优选（SHIGUANG SELECT），演示时可整体替换为论文题目名称
- **主题**：浅色主题，**不使用紫色与橙色**，无大面积深色块
- **配色**：主色青绿 `#14A89E`，辅助色天空蓝 `#3494E6`；玫红 `#EC4C6F` 表示售价 / 危险；森绿 `#1CA36B` 表示成功；柠檬黄 `#E5BF30` 表示提醒；中性色为带青色倾向的灰青 `ink` 色阶
- **字体**：系统无衬线字体栈 + 等宽数字（`font-variant-numeric: tabular-nums`），不加载任何外部字体
- **设计稿画板**：每个业务页面外层为「桌面端 1440px 设计稿」画板，含顶部设计导航条、画板标题条与底部的「布局与视觉 / 交互与状态 / Mock 说明」三列设计说明

## 一、打开方式

**方式 1（最简单）**：直接双击 `ui-design/index.html`，用 Chrome / Edge 打开。所有脚本、样式、图标、商品插画均为本地相对路径，`file://` 下即可完整渲染与交互。

**方式 2（推荐，本地 HTTP 服务）**：在 `ui-design` 目录启动任意静态服务器后访问：

```bash
cd ui-design
python -m http.server 8080
# 浏览器打开 http://localhost:8080/
```

> 说明：通过 `file://` 打开时部分浏览器会限制 `localStorage`，代码已做内存兜底；使用 HTTP 方式可完整体验购物车、收藏、订单、工单的刷新后保留效果。

进入门户后：

1. `index.html` — 页面总览：28 个页面入口、交互能力与目录结构说明
2. `design-system.html` — 设计规范：色阶、字体层级、间距圆角、阴影、按钮 / 表单 / 卡片 / 状态组件示例，弹窗、抽屉、Toast 可直接点击预览
3. `icons.html` — 图标库：110 个线性图标，支持按英文名 / 中文含义 / 分组搜索、点击复制 SVG 代码
4. `pages/*.html` — 28 个独立页面设计稿

## 二、目录结构

```
ui-design/
├─ index.html                页面总览（门户）
├─ design-system.html        设计规范
├─ icons.html                图标库
├─ pages/                    28 个独立页面入口（每个页面一个 HTML，data-page 指定模板）
│  ├─ login.html / register.html / home.html / products.html / product-detail.html
│  ├─ cart.html / checkout.html / orders.html / order-detail.html
│  ├─ account-profile.html / account-favorites.html / account-reviews.html
│  ├─ assistant.html / account-tickets.html / ticket-detail.html
│  ├─ admin.html / admin-users.html / admin-categories.html / admin-products.html
│  ├─ admin-orders.html / admin-reviews.html / admin-recommend.html
│  ├─ admin-ai-knowledge.html / admin-ai-tickets.html / admin-ai-quality.html / admin-jobs.html
│  └─ 403.html / 404.html
└─ assets/
   ├─ css/
   │  ├─ tokens.css          设计令牌（色板、字号、圆角、阴影、动效、布局变量）
   │  ├─ base.css            重置、排版、栅格与工具类
   │  ├─ components.css      通用组件（按钮、表单、标签、徽章、卡片、表格、分页、头像、评分、时间线、弹窗、抽屉、Toast 等）
   │  ├─ layout.css          用户端页头页脚、管理端侧栏外壳、设计稿画板
   │  └─ pages.css           页面级与业务组件样式
   ├─ js/
   │  ├─ icons-data.js       图标源数据（ICON_LIB：名称 / 中文含义 / 分组 / SVG path）
   │  ├─ icons.js            window.icon(name, size, cls) 内联 SVG 渲染函数
   │  ├─ mock-data.js        window.MOCK 全量 Mock 数据
   │  ├─ shell.js            window.UI：状态、通用组件、布局外壳、画板包装、路由启动
   │  ├─ pages-user.js       登录 / 注册 / 首页 / 商品列表 / 商品详情
   │  ├─ pages-shop.js       购物车 / 确认订单 / 我的订单 / 订单详情 / 403 / 404
   │  ├─ pages-account.js    个人资料与偏好 / 我的收藏 / 我的评价 / 我的工单 / 工单详情
   │  ├─ pages-ai.js         AI 智能客服
   │  ├─ pages-admin.js      经营概览 / 用户管理 / 分类管理
   │  ├─ pages-admin2.js     商品管理 / 订单管理 / 评价管理
   │  ├─ pages-admin3.js     推荐运营 / 知识库管理 / AI 工单管理 / AI 质量评测 / 任务中心
   │  ├─ pages-portal.js     页面总览 / 设计规范 / 图标库
   │  ├─ app.js              事件委托交互层（UI.actions）与模拟交互逻辑
   ├─ icons/                 110 个独立图标 SVG（{name}.svg）+ sprite.svg 雪碧图
   └─ img/products/          18 张本地商品占位插画 SVG
```

## 三、页面清单（28 个独立页面 + 3 个门户页）

### 用户端（15）

| 页面 | 文件 | 路由 | 设计要点 |
| --- | --- | --- | --- |
| 登录 | `pages/login.html` | `/login` | 左右分栏品牌视觉、表单校验、密码显隐、普通用户 / 管理员快捷登录 |
| 注册 | `pages/register.html` | `/register` | 验证码 60 秒倒计时、密码强度条、协议确认校验 |
| 首页 | `pages/home.html` | `/` | Hero、8 大分类导航、为你推荐 / 热销 / 新品三组信息流、换一批、不感兴趣 |
| 商品列表 / 搜索 | `pages/products.html` | `/products` | 左侧分类 / 价格 / 评分 / 库存筛选，排序、条件 Chip、4 列网格与分页 |
| 商品详情 | `pages/product-detail.html` | `/products/:id` | 图集切换、价格与促销、规格数量、相似推荐理由、评价列表、可解释推荐说明 |
| 购物车 | `pages/cart.html` | `/cart` | 勾选、全选、数量步进、失效商品、满减摘要、CART_COOCCUR 凑单联动 |
| 确认订单 / 结算 | `pages/checkout.html` | `/checkout` | 四步进度、地址选择、配送方式、商品清单、订单备注、模拟支付弹窗 |
| 我的订单 | `pages/orders.html` | `/orders` | 状态 Tab、模拟支付、取消、确认收货、再次购买、删除 |
| 订单详情 | `pages/order-detail.html` | `/orders/:id` | 状态头、物流与状态时间线、金额明细、收货信息 |
| 个人资料与偏好 | `pages/account-profile.html` | `/account/profile` | 资料编辑、头像换色、推荐偏好（品类 / 价格 / 品牌 / 时间）、收货地址管理 |
| 我的收藏 | `pages/account-favorites.html` | `/account/favorites` | 降价提示、收藏筛选、加购、取消收藏、失效收藏清理 |
| 我的评价 | `pages/account-reviews.html` | `/account/reviews` | 待评价 / 已评价 Tab、星级与晒图弹窗、编辑 / 删除已评价 |
| AI 智能客服 | `pages/assistant.html` | `/assistant` | 会话侧栏 + 对话主区：工具调用轨迹、逐字流式输出、停止生成、商品卡、知识库引用、工单草稿确认 |
| 我的工单 | `pages/account-tickets.html` | `/account/tickets` | 工单列表、状态筛选、新建工单、对话线程、关闭工单 |
| 工单详情 | `pages/ticket-detail.html` | `/account/tickets/:id` | 工单状态、AI 会话快照、留言与模拟客服自动回复 |

### 管理端（11）

| 页面 | 文件 | 路由 | 设计要点 |
| --- | --- | --- | --- |
| 经营概览 | `pages/admin.html` | `/admin` | 4 个 KPI、成交趋势折线图、渠道环形图、场景效果、热销 / 热搜榜单、AI 摘要 |
| 用户管理 | `pages/admin-users.html` | `/admin/users` | 关键词 / 角色 / 状态筛选、用户详情抽屉、账号启停 |
| 分类管理 | `pages/admin-categories.html` | `/admin/categories` | 分类树、编辑表单、图标选择器、新增 / 保存 / 删除（有商品时阻止删除）、二级分类改名同步商品 |
| 商品管理 | `pages/admin-products.html` | `/admin/products` | 列表筛选、商品编辑抽屉、主图选择、上下架、新增商品 |
| 订单管理 | `pages/admin-orders.html` | `/admin/orders` | 状态 / 关键词筛选、订单详情抽屉、发货、完成、关闭订单 |
| 评价管理 | `pages/admin-reviews.html` | `/admin/reviews` | 状态 Tab、评价筛选、显示 / 隐藏、商家回复、删除 |
| 推荐运营 | `pages/admin-recommend.html` | `/admin/recommend` | 4 个场景权重（合计须为 100）、通用参数、版本发布 / 回滚、离线评测对比 |
| 知识库管理 | `pages/admin-ai-knowledge.html` | `/admin/ai/knowledge` | 文档列表、正文 / 分块 / 版本 Tab、新建与上传、发布新版本、回滚、重建索引、下线 |
| AI 工单管理 | `pages/admin-ai-tickets.html` | `/admin/ai/tickets` | 工单列表、AI 会话快照、回复、解决、关闭、重开 |
| AI 质量评测 | `pages/admin-ai-quality.html` | `/admin/ai/quality` | 质量指标、趋势与分布、案例列表、复核判定、跳转知识库 |
| 任务中心 | `pages/admin-jobs.html` | `/admin/jobs` | 任务类型筛选、手动触发任务、运行状态与结果日志抽屉、失败重试 |

### 异常状态（2）

| 页面 | 文件 | 路由 | 设计要点 |
| --- | --- | --- | --- |
| 403 无权限 | `pages/403.html` | `/403` | 越权说明、返回首页 / 管理端入口、推荐商品与 AI 客服引导 |
| 404 页面不存在 | `pages/404.html` | `/404` | 走失提示、快捷入口、推荐商品 |

### 设计门户（3）

`index.html`（页面总览）、`design-system.html`（设计规范）、`icons.html`（图标库）。

## 四、设计规范与组件

- **色彩**：`brand`（青绿，10 级）、`sky`（天空蓝，9 级）、`rose`（玫红，9 级）、`green`（森绿，6 级）、`yellow`（柠檬黄，5 级）、`ink`（灰青中性色，8 级）及语义背景 / 描边色，全部定义在 `assets/css/tokens.css`，详见 `design-system.html`。
- **组件**：按钮（primary / secondary / outline / ghost / soft / danger / danger-soft，xs–lg 尺寸与禁用态）、输入框 / 文本域 / 选择器 / 开关 / 复选 / 单选 / 文件上传、表单校验、标签 / 徽章 / 推荐理由 Chip、统计卡、商品卡、AI 商品卡、表格、分页、头像、星级、时间线、进度条 / 仪表条、Alert、空状态、弹窗（Modal）、抽屉（Drawer）、Toast、消息气泡、工单线程、步骤条、代码块等。
- **图标**：110 个 24×24 线性图标（`stroke="currentColor"`），分为「导航与通用 47 / 商城与交易 12 / AI 与推荐 18 / 数据与管理 13 / 状态与反馈 8 / 品类图示 12」六组。
  - 页面内使用：`icon('name', size, className)` 返回内联 SVG
  - 独立文件：`assets/icons/{name}.svg`
  - 雪碧图：`assets/icons/sprite.svg`（`<symbol id="i-{name}">`）
  - 新增图标：在 `assets/js/icons-data.js` 的 `ICON_LIB` 中追加 `{ name, label, group, body }`，并按同结构生成独立 SVG 即可
- **商品插画**：`assets/img/products/` 下 18 张本地 SVG 占位图，统一清新浅色风格。

## 五、Mock 数据与交互说明

所有数据位于 `assets/js/mock-data.js`（挂载在 `window.MOCK`），均为虚构演示数据，不包含任何真实用户信息或密钥。

| 数据 | 规模 |
| --- | --- |
| 推荐理由字典 `M.reasons` | 9 类：`SIMILAR_BEHAVIOR`、`CART_COOCCUR`、`CONTENT_SIMILAR`、`COLD_START_PREF`、`PREFERENCE_CATEGORY`、`HOT_CATEGORY`、`HOT_GLOBAL`、`NEW_EXPLORE`、`AI_FILTER` |
| 分类 `M.cats` | 8 个一级分类（含二级分类） |
| 商品 `M.products` | 24 件（`p01`–`p24`，含标签、属性、理由代码、缺货 / 下架状态） |
| 当前用户 `M.user` / 地址 | 林小满；3 个收货地址 |
| 订单 `M.orders` | 6 笔，覆盖 PENDING_PAYMENT、PAID、SHIPPED、COMPLETED、CANCELLED |
| 工单 `M.tickets` | 4 张，覆盖 OPEN、IN_PROGRESS、RESOLVED、CLOSED |
| AI 会话 `M.sessions` | 3 个（含工具轨迹、商品卡、引用、工单草稿） |
| 知识库 `M.kbDocs` | 12 篇（9 篇已发布、2 篇草稿、1 篇索引失败 `k12`） |
| AI 质量案例 `M.qualityCases` | 6 个 |
| 推荐运营 `M.recommend` | 4 个场景：`HOME_FEED`、`PRODUCT_SIMILAR`、`CART_RELATED`、`AI_CHAT`；权重、8 个通用参数、版本记录、离线评测指标 |
| 管理端 | 13 个用户、11 条评价、8 条任务日志、仪表盘趋势 / 占比 / 榜单数据 |

**可交互能力（均由 `assets/js/app.js` 的 `UI.actions` 事件委托驱动）**

- 登录 / 注册：字段级校验、验证码倒计时、密码强度、快捷登录跳转对应端
- 首页 / 列表 / 详情：Tab 切换、换一批、不感兴趣、筛选排序分页、加购、收藏、图集切换、立即购买
- 购物车与支付：勾选 / 全选 / 数量 / 删除 / 移入收藏、满 300 减 20 / 满 200 减 10、提交订单 → 模拟支付弹窗 → 生成订单、订单支付 / 取消 / 确认收货 / 删除
- 个人中心：资料与偏好保存、头像换色、地址增删改默认、收藏筛选与清理、写评价 / 编辑 / 删除、工单新建 / 留言 / 自动回复 / 关闭
- AI 智能客服：发送问题后依次展示工具调用轨迹（执行中 → 完成 + 耗时），回答逐字流式输出，可随时停止；命中推荐类问题返回带理由的商品卡与知识库引用，命中售后类问题生成工单草稿，**只有点击「确认创建工单」才会新增工单**；支持复制、点赞 / 点踩、重新生成、清空会话、删除会话、引用来源预览
- 管理端：列表筛选 / 搜索 / 分页、抽屉查看与编辑、上下架、发货、评价显示 / 隐藏 / 回复、分类树编辑与校验、推荐权重合计校验与发布 / 回滚、知识库发布 / 回滚 / 重索引 / 下线、工单回复 / 解决 / 关闭 / 重开、质量复核、任务触发与重试

**AI 流式事件的页面映射**（对应需求文档 SSE 事件）：`meta` → 消息头与模型标识；`tool_status` → 工具调用轨迹；`delta` → 逐字输出；`products` → AI 商品卡（`AI_CHAT` 场景）；`citations` → 引用角标与来源 Chip；`ticket_draft` → 工单草稿卡片（需用户确认）；`done` → 操作栏（复制 / 评价 / 重新生成）；`error` → 知识库索引失败状态（`k12`）与任务失败日志。

## 六、本地持久化与重置

以下状态写入浏览器 `localStorage`，刷新后保留：

- `sg_v1_cart` 购物车
- `sg_v1_favs` 收藏
- `sg_v1_orders` 订单（在 Mock 订单基础上叠加）
- `sg_v1_tickets` 工单（在 Mock 工单基础上叠加）

其余修改（商品编辑、分类修改、推荐权重、知识库发布、任务日志、AI 会话等）仅保存在当前页面内存中，刷新即恢复初始 Mock 状态。

**重置演示数据**：在任意页面打开浏览器开发者工具 Console 执行：

```js
Object.keys(localStorage).filter(k => k.startsWith('sg_v1_')).forEach(k => localStorage.removeItem(k));
location.reload();
```

或在浏览器「站点设置 → 清除数据」中清除本站点数据即可。

## 七、验证记录

- 全部 JS 文件通过 `node --check` 语法检查
- 31 个页面（28 个业务页 + 3 个门户页）通过无头 Chrome 逐页加载验证：无控制台报错 / 异常、无失效站内链接、无破图、无横向溢出、无深色大色块，渲染 DOM 中使用的样式类全部在 CSS 中定义
- 端到端交互验证通过：登录校验与快捷登录、注册验证码倒计时与协议校验、首页加购 / 收藏 / Tab / 换一批 / 不感兴趣、详情图集 / 加购 / 立即购买、购物车全选 / 数量 / 满减 / 去结算、结算提交与模拟支付、订单模拟支付、偏好保存与新增地址、写评价提交、AI 推荐类流式回答（4 步工具轨迹 + 商品卡 + 2 条引用）、AI 售后类工单草稿确认创建、工单留言与自动回复、分类新增 / 保存 / 删除 / 商品占用阻止删除 / 二级分类改名同步、推荐权重校验 / 发布 / 回滚、知识库发布新版本、任务触发与完成、用户启停、商品保存、订单发货、评价隐藏、AI 工单回复、设计规范弹窗 / 抽屉 / Toast、图标库搜索（110 → 1）

## 八、范围说明

本目录为**纯 UI 设计稿与前端 Mock 演示**，不包含数据库脚本、SpringBoot 后端或 Vue 工程代码；文中出现的订单号、工单号、指标、用户名等均为虚构演示数据。
