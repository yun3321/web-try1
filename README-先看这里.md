# cpsharing —— 新能源汽车充电桩共享服务平台（完整版）

> **已验证**：50 个 Java 源文件编译通过；数据库 11 张表；28 项接口全流程测试全部通过。

## 〇、启动前确认

`src/main/resources/application.yml` 里的数据库账号密码已配置为本机实测可用的 `root / root`。
如果你的 MySQL 密码不是这个，改这一行：

```yaml
spring:
  datasource:
    password: root      # ← 改成你自己的密码
```

数据库 `cpsharing` 已经建好，表和数据都已经灌入，**直接启动即可**。

## 一、在 IDEA 里运行
1. IDEA → File → Open → `D:\cpsharing`
2. 打开 `src/main/java/com/cpsharing/CpsharingApplication.java`，点绿色三角
3. 浏览器打开 <http://localhost:8080/login.html>

| 账号 | 密码 | 角色 | 能做什么 |
|---|---|---|---|
| admin | 123456 | 平台管理员 | 全部功能 + 系统管理 |
| zhang | 123456 | 站点管理员 | 站点/设备/工单处理，无系统管理 |
| li | 123456 | 车主 | 预约、充电、支付、评价、保养信用分 |

> 这三个是应用内的登录账号，跟 MySQL 的账号密码不是一回事。

## 二、功能总览（都能在页面上点）

| 页面 | 功能 |
|---|---|
| 站点管理 | 按名称/地址搜索、按距离排序（Haversine 在 SQL 中计算）、按状态筛选、新增站点 |
| 设备管理 | 按站点/类型/状态筛选、新增充电桩、报修、复位 |
| 预约排队 | 提交预约（**时间冲突自动拦截**）、到站签到、取消、**超时释放**、排队号 |
| 充电与计费 | 开始充电 → 录入电量与时长 → **峰谷电价自动计费** → 支付模拟 |
| 故障运维 | 上报故障（设备自动转维护中）→ 派单 → 处理完成（设备恢复）→ 关闭 |
| 评价信用 | 提交 1-5 星评价、信用分实时显示、**每次变动可追溯到原因** |
| 运营看板 | 累计充电量/收入/利用率/故障率、近 7 天柱状图、设备状态饼图、峰谷占比、各站点充电量 |
| 系统管理 | 峰谷电价配置、用户列表（**手机号已脱敏**）、操作审计日志 |

## 三、数据库（11 张表）

| 表名 | 用途 | 初始数据 |
|---|---|---|
| sys_user | 用户与角色 | 3 个账号 |
| station | 充电站点 | 3 个 |
| device | 充电桩设备 | 30 台 |
| device_status_log | 设备状态变更日志 | 3 条 |
| price_plan | 峰谷电价方案 | 1 套 |
| reservation | 预约与排队 | 3 条 |
| charging_order | 充电订单与账单 | 7 条 |
| fault_ticket | 故障工单 | 3 条 |
| eval | 站点评价 | 3 条 |
| credit_log | 信用分变更 | 3 条 |
| sys_log | 操作审计日志 | 3 条 |

建表脚本：`sql/02-schema.sql`；数据脚本：`sql/03-data.sql`。

## 四、安全加固（对应任务书 4 类要求）

| 要求 | 实现方式 | 验证方法 |
|---|---|---|
| ① 身份鉴别 | 连续 5 次密码错误锁定 15 分钟、禁用账号拒绝、30 分钟会话超时、登录留痕 | 输错 5 次看提示 |
| ② 访问控制 | 拦截器按角色放行：车主不能改站点设备、管理接口仅平台管理员 | 用 li 登录改设备 → 403 |
| ③ 注入与脚本 | MyBatis 全部 `#{}` 参数化（预编译）、前端 `esc()` 转义、参数格式校验 | 站点名填 `<script>` 原样显示 |
| ④ 敏感信息 | 手机号脱敏 `138****0001`、登录不返回密码、操作审计日志 | 系统管理页看用户列表 |

## 五、计费规则（说明书里可以直接引用）

- 峰：08:00-11:00、18:00-21:00，1.25 元/度
- 平：其余时段，0.85 元/度
- 谷：23:00-07:00，0.45 元/度
- 服务费：0.80 元/度
- 总费用 = 电量 × 电价 + 电量 × 服务费

## 六、注意事项

**每次启动会重建数据库**（`application.yml` 里 `mode: always`）。演示录入数据前，改成：

```yaml
spring:
  sql:
    init:
      mode: never
```

## 七、和 Spring Boot 3 的差异

本机离线仓库只有 Spring Boot **4.0.9**，所以 pom 用的是 4.0.9：
- 依赖名 `spring-boot-starter-webmvc`（Boot 3 叫 `spring-boot-starter-web`）
- Jackson 包 `tools.jackson.core`（Boot 3 是 `com.fasterxml.jackson.core`）

想换回 Boot 3：改 pom 里 parent 版本和上面两个依赖名，Java 代码不用动。

## 八、常见问题

- `Access denied for user 'root'`：`application.yml` 密码不对
- `Unknown database 'cpsharing'`：执行 `sql/01-create-database.sql`
- 端口被占用：改 `application.yml` 的 `server.port`
- 图表不出来：`echarts.min.js` 是离线简化版，可下载官方文件覆盖
