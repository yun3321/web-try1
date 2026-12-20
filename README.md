# cpsharing —— 新能源汽车充电桩共享服务平台

Spring Boot + MyBatis + MySQL 的学生实训项目，包含充电站/充电桩管理、预约、充电计费、故障工单、评价与后台统计。

## 技术栈

| 层次 | 技术 |
| --- | --- |
| 后端框架 | Spring Boot 4.0.9（spring-boot-starter-webmvc） |
| 持久层 | MyBatis 4.0.1（mybatis-spring-boot-starter，XML Mapper） |
| 数据库 | MySQL 8.x + HikariCP |
| 前端 | 原生 HTML/CSS/JS + ECharts（`src/main/resources/static`） |
| 构建 | Maven 3.8+，编译目标 Java 17 |

## 目录结构

```
D:\cpsharing
├── pom.xml
├── README.md
├── sql/                      # 手工执行用脚本（01 建库 / 02 建表 / 03 模拟数据）
├── src
│   ├── main
│   │   ├── java/com/cpsharing
│   │   │   ├── common/       # 统一返回 Result、分页、异常处理、登录拦截器
│   │   │   ├── config/       # WebConfig（拦截器注册、静态资源）
│   │   │   ├── controller/   # 9 个 REST 控制器
│   │   │   ├── dto/          # 请求/查询参数对象
│   │   │   ├── entity/       # 9 个实体
│   │   │   ├── mapper/       # MyBatis Mapper 接口
│   │   │   └── service/      # 业务逻辑（计费、预约、故障、统计等）
│   │   └── resources
│   │       ├── application.yml
│   │       ├── schema.sql / data.sql   # 启动时自动建表 + 灌数据
│   │       ├── mapper/*.xml            # SQL 映射
│   │       └── static/                 # login.html、index.html、echarts
│   └── test/java/com/cpsharing/SmokeTest.java
└── target/                   # 已编译产物（classes）
```

## 环境要求

- JDK 17 或更高（本机为 JDK 21：`D:\Java`，pom 里编译目标 fixed 为 17，用 21 编译没问题）
- Maven 3.8+（本机：`D:\Maven\apache-maven-3.10.1`）
- MySQL 5.5.28，本机已作为服务运行，监听 `3306`
  - 真实数据目录是 `C:\ProgramData\MySQL\MySQL Server 5.5\Data\`（不是安装目录下的 `data`）

## 数据库

`application.yml` 里当前连接（已按本机实际账号改好）：

```
url:      jdbc:mysql://localhost:3306/cpsharing?...&useSSL=false
username: root
password: 017210
```

`cpsharing` 库已经建好，库里有 11 张表，`spring.sql.init.mode=always` 每次启动会重建表并灌回演示数据。

两种初始化方式，任选其一：

1. **自动（推荐）**：只要 `cpsharing` 这个库存在，启动时会按 `spring.sql.init.mode=always` 自动执行
   `schema.sql` + `data.sql`（每次重启都会重置数据）。**应用实际用的是 `src/main/resources/` 下的这两个文件。**
2. **手工**：用 Navicat / SQLyog / 命令行依次执行 `sql/01-create-database.sql`、`sql/02-schema.sql`、`sql/03-data.sql`。

> ⚠️ `sql/02-schema.sql` 是旧副本，`sys_user` 表比 `src/main/resources/schema.sql` 少了
> `login_fail`、`lock_until` 两列（登录锁定功能要用）。手工建表请以 `resources` 下的那份为准，
> 否则登录接口会报错。
>
> 不想每次启动重置数据，把 `spring.sql.init.mode` 改成 `never`。

## 端口

`server.port: 8080`。如果启动报 `Port 8080 was already in use`，说明有别的程序占着 8080
（本机曾有一个 PID 31080 的旧 Spring 实例），在任务管理器里结束它，或把 `server.port` 改成 8081。

## 在 IDEA 中运行

1. IDEA → `File` → `Open`，选择 `D:\cpsharing`（或直接选 `pom.xml`），以 Maven 项目打开。
2. 项目 JDK 已配置为 21（`File → Project Structure → Project SDK`）。如果提示找不到 SDK，选本机 `D:\Java`。
3. 等 Maven 依赖下载完成（首次会下载 Spring Boot 4.0.9 依赖，用的是 `~/.m2/settings.xml` 里的阿里云镜像）。
4. 运行 `com.cpsharing.CpsharingApplication`（已自带 Spring Boot 运行配置 `CpsharingApplication`）。
5. 浏览器访问 <http://localhost:8080/login.html>（或 <http://localhost:8080/index.html>）。

命令行运行：

```bash
mvn spring-boot:run
# 或
mvn clean package && java -jar target/cpsharing-1.0.0.jar
```

## 演示账号

| 账号 | 密码 | 角色 |
| --- | --- | --- |
| admin | 123456 | 平台管理员 |
| zhang | 123456 | 站点管理员 |
| li | 123456 | 车主 |

## 身份鉴别与安全机制（已加固）

- 注册页：<http://localhost:8080/register.html>，公开注册只写入 `role=DRIVER` 的车主账号，管理员账号不开放注册。
- 注册接口：`POST /api/auth/register`，参数为 `username`、`password`、`realName`、`phone`；密码经 BCrypt 加盐哈希后入库，数据库不存明文。
- 登录接口：`POST /api/auth/login`，需先通过图形验证码（`GET /api/auth/captcha`）；成功后重建会话，Session 记录 `loginUser`、`username`、`loginName`、`role`、`stationId`，会话 30 分钟超时，不存放密码。
- 连续失败 5 次锁定 15 分钟；主页通过 `GET /api/auth/me` 读取 Session，右上角显示“姓名（账号 · 角色）”。
- 加固措施与实现位置详见 `安全加固说明.md`（身份鉴别、访问控制、注入与脚本防护、敏感信息与文件安全四类）。

## 已验证（2026-12-05）

- `mvn -DskipTests compile` → **BUILD SUCCESS**（50 个 Java 源文件，release 17）
- 连真实 MySQL（root/017210）启动成功，`schema.sql` + `data.sql` 自动执行无报错
- 库内数据：用户 3 / 站点 3 / 充电桩 30 / 订单 7 / 预约 3 / 工单 3 / 评价 3 / 计价方案 1
- `POST /api/auth/login`（admin/123456）→ `code:200`，返回角色 `PLATFORM_ADMIN`
- 带 session `GET /api/stations?page=1&size=3` → `code:200`，返回 3 个站点及其桩数
- `GET /api/auth/me` → `code:200`，返回当前登录人
- 静态页 `/login.html`、`/index.html` → `HTTP 200`

## 已验证（2026-12-19）

- 浏览器实际打开 `/register.html`，注册 chen/陈玉婷成功，`sys_user` 新增第 4 条 `DRIVER` 记录
- 使用 chen/123456 登录成功，主页右上角显示“陈玉婷（chen · 车主）”
- 重新打开 `/login.html`，Cookie 自动填充 `chen` 和密码，页面显示自动填充提示
- `GET /api/auth/me` 返回 id、username、loginName、role、stationId
