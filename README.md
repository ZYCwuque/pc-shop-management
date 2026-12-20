# 电脑店管理系统

基于 [RuoYi-Vue 3.9.0](https://gitee.com/y_project/RuoYi-Vue) 开发的 B2C 电子产品电商管理系统，涵盖商品、购物车、订单、售后等业务流程，并附带系统分析与功能实现说明文档。

## 技术栈

| 端 | 技术 |
|---|---|
| 后端 | Java 8、Spring Boot 2.5.15、Spring Security、JWT、MyBatis、Druid、MySQL 8、Redis、Quartz |
| 前端 | Vue 3、Vite 6、Element Plus、Pinia、Vue Router、ECharts、Axios |

## 功能模块

- **商品管理**：商品列表（步骤条 / 卡片视图）、分类管理、商品图片维护
- **购物车**：加入购物车、数量修改、结算
- **订单管理**：下单、订单列表、我的订单、订单状态流转
- **售后管理**：售后申请与处理、ECharts 数据图表
- **商城首页**：轮播图、分类入口、商品推荐
- **系统管理**：用户、角色、菜单、部门、字典、参数、日志等（若依内置）

## 目录结构

```
.
├── backend/                 # Spring Boot 后端（多模块 Maven 工程）
│   ├── ruoyi-admin/         # 启动模块与配置
│   ├── ruoyi-manage/        # 商城业务模块（商品/购物车/订单/售后）
│   ├── ruoyi-common/        # 通用工具
│   ├── ruoyi-framework/     # 框架核心
│   ├── ruoyi-system/        # 系统管理
│   ├── ruoyi-generator/     # 代码生成
│   └── ruoyi-quartz/        # 定时任务
├── frontend/                # Vue 3 前端
│   ├── src/views/manage/    # 商城业务页面
│   ├── src/api/manage/      # 商城业务接口
│   └── public/images/       # 分类图标等静态资源
├── sql/                     # 数据库脚本
│   ├── book-mis.sql         # 完整数据库导出（含演示数据，推荐导入）
│   ├── ry_20250522.sql      # 若依基础表结构
│   ├── quartz.sql           # 定时任务表
│   └── *.sql                # 业务字段变更补丁
├── docs/                    # 设计文档
│   └── 设计说明/            # 系统分析文档、各功能实现说明
├── LICENSE                  # MIT 协议
└── README.md
```

## 快速开始

### 1. 环境准备

- JDK 1.8+、Maven 3.6+
- MySQL 8.0+（数据库脚本使用了 `utf8mb4_0900_ai_ci` 排序规则，MySQL 5.7 无法导入）
- Redis 5+（**必须先启动**，登录验证码、Token 缓存都依赖 Redis）
- Node.js 18+（推荐 20+）、npm（Vite 6 要求 Node 18 及以上）

### 2. 导入数据库

新建数据库 `book-mis`（utf8mb4），导入 `sql/book-mis.sql`：

```bash
mysql -u root -p -e "CREATE DATABASE \`book-mis\` DEFAULT CHARACTER SET utf8mb4;"
mysql -u root -p book-mis < sql/book-mis.sql
```

> `sql/book-mis.sql` 是完整导出（26 张表 + 演示数据，含商品、订单、售后及菜单），**推荐直接导入这一个**。其中的收货人姓名、手机号、地址等个人信息已替换为示例数据（如 `示例用户` / `13800138000`），可直接导入使用。
> `sql/ry_20250522.sql` 只有若依基础表，不含 `tb_products`、`tb_orders` 等业务表和业务菜单，单独导入无法使用商城功能。

### 3. 隐私与本地配置（首次运行必须填写自己的值）

仓库中**不包含任何真实密码、令牌或个人隐私信息**，以下配置均为占位符，请按自己的本机环境填写。
可以**直接修改 yml 文件中的默认值**，也可以**设置同名环境变量**（环境变量优先）。

| 配置项 | 文件 | 占位符 / 环境变量 | 说明 |
|---|---|---|---|
| MySQL 地址 | `backend/ruoyi-admin/src/main/resources/application-druid.yml` | `${DB_HOST:localhost}` | 数据库主机 |
| MySQL 端口 | 同上 | `${DB_PORT:3306}` | 数据库端口 |
| 数据库名 | 同上 | `${DB_NAME:book-mis}` | 与第 2 步创建的库名一致 |
| MySQL 用户名 | 同上 | `${DB_USERNAME:root}` | 自己的 MySQL 用户名 |
| MySQL 密码 | 同上 | `${DB_PASSWORD:YOUR_DB_PASSWORD}` | **必须改为自己的 MySQL 密码** |
| Druid 控制台账号 | 同上 | `${DRUID_USERNAME:ruoyi}` | 访问 `/druid` 时使用，可自行设置 |
| Druid 控制台密码 | 同上 | `${DRUID_PASSWORD:YOUR_DRUID_PASSWORD}` | **必须改为自己的密码** |
| Redis 地址/端口/库 | `backend/ruoyi-admin/src/main/resources/application.yml` | `${REDIS_HOST:localhost}` `${REDIS_PORT:6379}` `${REDIS_DATABASE:0}` | 按本机 Redis 填写 |
| Redis 密码 | 同上 | `${REDIS_PASSWORD:}` | 本机 Redis 无密码则留空 |
| JWT 令牌密钥 | 同上 | `${TOKEN_SECRET:YOURTOKENSECRETKEYCHANGEME00000000}` | **建议改为自己的随机字符串** |

> 如果启动时报数据库连接失败，可把 JDBC URL 里的 `useSSL=true` 改为 `useSSL=false`。
> 文件上传目录 `ruoyi.profile` 已设为 `${user.dir}/uploadPath`，会自动创建，无需修改；日志输出到 `${user.dir}/logs`。

### 4. 启动项目

```bash
# 0. 确保本机 Redis 已启动（如 redis-server / Windows 服务）
redis-cli ping   # 返回 PONG 即可

# 1. 后端
cd backend
mvn clean package -DskipTests
java -jar ruoyi-admin/target/ruoyi-admin.jar
# 或在 IDEA 中运行 com.ruoyi.RuoYiApplication，默认端口 8080
# 日志输出在 backend/logs/ 目录

# 2. 前端
cd frontend
npm install        # 或 npm ci（已提交 package-lock.json）
npm run dev
# 访问 http://localhost:80（端口被占用时 Vite 会自动换端口，以终端输出为准）
```

管理员账号：`admin` / `admin123`（若依默认）。
数据库中另有演示账号 `boss`（老板）、`buyer`（买家）、`AfterSales` / `AfterSales2`（售后工程师），密码未在文档中记录，可用 `admin` 登录后在「系统管理 → 用户管理」中重置。

## 文档索引

- [系统分析文档](docs/设计说明/系统分析文档.md)
- [轮播图实现说明](docs/设计说明/轮播图实现说明.md)
- [时间线实现说明](docs/设计说明/时间线实现说明.md)
- [商品管理步骤条实现说明](docs/设计说明/商品管理步骤条实现说明.md)
- [售后管理 ECharts 图表实现说明](docs/设计说明/售后管理Echart图表实现说明.md)
