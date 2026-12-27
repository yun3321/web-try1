-- ========== 建表脚本（MySQL 5.5 兼容版） ==========
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS sys_log;
DROP TABLE IF EXISTS fault_ticket;
DROP TABLE IF EXISTS charging_order;
DROP TABLE IF EXISTS reservation;
DROP TABLE IF EXISTS price_plan;
DROP TABLE IF EXISTS eval;
DROP TABLE IF EXISTS credit_log;
DROP TABLE IF EXISTS device_status_log;
DROP TABLE IF EXISTS device;
DROP TABLE IF EXISTS station;
DROP TABLE IF EXISTS sys_user;
SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE sys_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username    VARCHAR(50)  NOT NULL COMMENT '登录账号',
    password    VARCHAR(100) NOT NULL COMMENT '密码（正式版存BCrypt哈希）',
    real_name   VARCHAR(50)           COMMENT '姓名',
    phone       VARCHAR(20)           COMMENT '手机号（展示需脱敏）',
    role        VARCHAR(30)  NOT NULL COMMENT 'PLATFORM_ADMIN/STATION_ADMIN/DRIVER',
    station_id  BIGINT                COMMENT '站点管理员所属站点',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1正常 0禁用',
    create_time DATETIME,
    nickname    VARCHAR(50)           COMMENT '昵称（展示名，用户可修改）',
    avatar      VARCHAR(200)          COMMENT '头像文件名（上传后由系统生成）',
    last_login_time DATETIME          COMMENT '最近登录时间',
    last_login_ip   VARCHAR(64)       COMMENT '最近登录 IP',
    session_version INT      NOT NULL DEFAULT 1 COMMENT '会话版本：改密/改角色后递增，使旧会话失效',
    login_fail  INT          NOT NULL DEFAULT 0 COMMENT '连续登录失败次数',
    lock_until  DATETIME              COMMENT '锁定截止时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE station (
    id            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    name          VARCHAR(100)  NOT NULL COMMENT '站点名称',
    address       VARCHAR(200)           COMMENT '地址',
    longitude     DECIMAL(10,6) NOT NULL COMMENT '经度',
    latitude      DECIMAL(10,6) NOT NULL COMMENT '纬度',
    operator_name VARCHAR(100)           COMMENT '运营商',
    open_time     VARCHAR(50)            COMMENT '营业时间',
    status        TINYINT       NOT NULL DEFAULT 1 COMMENT '1营业 0停用',
    create_time   DATETIME,
    PRIMARY KEY (id),
    KEY idx_station_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='充电站点表';

CREATE TABLE device (
    id          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    device_no   VARCHAR(50)   NOT NULL COMMENT '桩编号',
    station_id  BIGINT        NOT NULL COMMENT '所属站点',
    charge_type VARCHAR(10)   NOT NULL COMMENT 'DC直流快充/AC交流慢充',
    power_kw    DECIMAL(8,2)  NOT NULL COMMENT '额定功率kW',
    gun_count   INT           NOT NULL DEFAULT 1 COMMENT '枪口数',
    status      TINYINT       NOT NULL DEFAULT 0 COMMENT '0空闲 1占用 2维护中 3离线',
    create_time DATETIME,
    PRIMARY KEY (id),
    UNIQUE KEY uk_device_no (device_no),
    KEY idx_device_station_status (station_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='充电桩设备表';

CREATE TABLE device_status_log (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    device_id   BIGINT   NOT NULL COMMENT '设备id',
    from_status TINYINT           COMMENT '变更前状态',
    to_status   TINYINT  NOT NULL COMMENT '变更后状态',
    operator_id BIGINT            COMMENT '操作人',
    remark      VARCHAR(200)      COMMENT '备注',
    change_time DATETIME,
    PRIMARY KEY (id),
    KEY idx_log_device (device_id, change_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备状态变更日志';

CREATE TABLE eval (
    id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id    BIGINT       NOT NULL COMMENT '评价人',
    station_id BIGINT       NOT NULL COMMENT '站点',
    device_id  BIGINT                COMMENT '设备（可空）',
    score      TINYINT      NOT NULL COMMENT '1-5星',
    content    VARCHAR(500)          COMMENT '评价内容',
    create_time DATETIME,
    PRIMARY KEY (id),
    KEY idx_eval_station (station_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评价表';

CREATE TABLE credit_log (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT      NOT NULL COMMENT '用户',
    change_val  INT         NOT NULL COMMENT '变化值，正加负减',
    before_val  INT         NOT NULL COMMENT '变化前',
    after_val   INT         NOT NULL COMMENT '变化后',
    reason      VARCHAR(200) NOT NULL COMMENT '变更原因（必须可追溯）',
    create_time DATETIME,
    PRIMARY KEY (id),
    KEY idx_credit_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='信用分变更记录';

-- ============ 以下是"完整项目"补充的表（预约/计费/工单/电价/审计） ============

CREATE TABLE price_plan (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    name        VARCHAR(50) NOT NULL COMMENT '方案名称',
    peak_start  TIME        NOT NULL COMMENT '峰时段开始',
    peak_end    TIME        NOT NULL COMMENT '峰时段结束',
    peak_price  DECIMAL(8,2) NOT NULL COMMENT '峰电服务价 元/度',
    flat_price  DECIMAL(8,2) NOT NULL COMMENT '平时电价 元/度',
    valley_price DECIMAL(8,2) NOT NULL COMMENT '谷电价 元/度',
    service_fee DECIMAL(8,2) NOT NULL DEFAULT 0.80 COMMENT '服务费 元/度',
    status      TINYINT     NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='峰谷电价方案';

CREATE TABLE reservation (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT   NOT NULL COMMENT '预约人',
    device_id   BIGINT   NOT NULL COMMENT '预约的设备',
    station_id  BIGINT   NOT NULL COMMENT '站点（冗余便于查询）',
    start_time  DATETIME NOT NULL COMMENT '预约开始时间',
    end_time    DATETIME NOT NULL COMMENT '预约结束时间',
    status      TINYINT  NOT NULL DEFAULT 0 COMMENT '0待签到 1已签到 2已完成 3超时释放 4已取消',
    queue_no    INT      NOT NULL DEFAULT 0 COMMENT '排队号',
    create_time DATETIME NOT NULL,
    PRIMARY KEY (id),
    KEY idx_res_device_time (device_id, start_time, end_time),
    KEY idx_res_user (user_id),
    KEY idx_res_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='充电预约与排队';

CREATE TABLE charging_order (
    id           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    order_no     VARCHAR(40) NOT NULL COMMENT '订单号',
    user_id      BIGINT      NOT NULL COMMENT '车主',
    device_id    BIGINT      NOT NULL COMMENT '充电桩',
    station_id   BIGINT      NOT NULL COMMENT '站点',
    reservation_id BIGINT              COMMENT '关联预约',
    start_time   DATETIME    NOT NULL COMMENT '开始充电时间',
    end_time     DATETIME              COMMENT '结束充电时间',
    power_kwh    DECIMAL(10,2)         COMMENT '充电电量 度',
    duration_min INT                   COMMENT '充电时长 分钟',
    elec_fee     DECIMAL(10,2)         COMMENT '电费',
    service_fee  DECIMAL(10,2)         COMMENT '服务费',
    total_fee    DECIMAL(10,2)         COMMENT '总费用',
    price_type   VARCHAR(10)           COMMENT '计费时段：峰/平/谷',
    status       TINYINT     NOT NULL DEFAULT 0 COMMENT '0充电中 1待支付 2已支付 3已取消',
    pay_time     DATETIME              COMMENT '支付时间',
    create_time  DATETIME    NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_ord_device (device_id, start_time),
    KEY idx_ord_user (user_id),
    KEY idx_ord_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='充电记录与账单';

CREATE TABLE fault_ticket (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    ticket_no   VARCHAR(40) NOT NULL COMMENT '工单号',
    device_id   BIGINT      NOT NULL COMMENT '设备',
    station_id  BIGINT      NOT NULL COMMENT '站点',
    reporter_id BIGINT      NOT NULL COMMENT '上报人',
    fault_type  VARCHAR(50) NOT NULL COMMENT '故障类型',
    description VARCHAR(500)         COMMENT '故障描述',
    status      TINYINT     NOT NULL DEFAULT 0 COMMENT '0待派单 1处理中 2已完成 3已关闭',
    handler_id  BIGINT               COMMENT '处理人',
    result      VARCHAR(500)         COMMENT '处理结果',
    create_time DATETIME    NOT NULL,
    finish_time DATETIME,
    PRIMARY KEY (id),
    UNIQUE KEY uk_ticket_no (ticket_no),
    KEY idx_ticket_status (status),
    KEY idx_ticket_device (device_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='故障报修工单';

CREATE TABLE sys_log (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT               COMMENT '操作人',
    username    VARCHAR(50)          COMMENT '操作人账号（脱敏后）',
    action      VARCHAR(100) NOT NULL COMMENT '操作',
    target      VARCHAR(200)         COMMENT '操作对象',
    ip          VARCHAR(50)          COMMENT '客户端IP',
    create_time DATETIME    NOT NULL,
    PRIMARY KEY (id),
    KEY idx_slog_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作审计日志';

