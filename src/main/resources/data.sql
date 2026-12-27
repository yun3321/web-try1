-- ========== 模拟数据：3 个站点、30 台桩、3 个账号 ==========
-- 密码为 BCrypt 加盐哈希（明文 123456），数据库不存明文；注册/重置密码时由后端哈希后入库
INSERT INTO sys_user (username, password, real_name, nickname, phone, role, station_id, status) VALUES
('admin', '$2a$10$xn6581oeFPy5w2HlhW6xueXKVBkr3UkC538HjYMyl2ZxdArrOU3qu', '平台管理员', '平台管理员', '13800000001', 'PLATFORM_ADMIN', NULL, 1),
('zhang', '$2a$10$xn6581oeFPy5w2HlhW6xueXKVBkr3UkC538HjYMyl2ZxdArrOU3qu', '站点管理员张', '张站长', '13800000002', 'STATION_ADMIN', 1, 1),
('li',    '$2a$10$xn6581oeFPy5w2HlhW6xueXKVBkr3UkC538HjYMyl2ZxdArrOU3qu', '车主李',       '李车主', '13800000003', 'DRIVER',         NULL, 1);

INSERT INTO station (id, name, address, longitude, latitude, operator_name, open_time, status) VALUES
(1, '西华大学西门充电站', '成都市金牛区土桥金周路999号', 103.976200, 30.730500, '西华能源', '00:00-24:00', 1),
(2, '郫都区蜀都万达充电站', '成都市郫都区犀浦街道蜀都大道', 103.925100, 30.740200, '国网充电', '06:00-23:00', 1),
(3, '犀浦社区充电站', '成都市郫都区犀浦镇犀浦路', 103.953300, 30.735800, '西华能源', '07:00-22:00', 0);

INSERT INTO device (device_no, station_id, charge_type, power_kw, gun_count, status) VALUES
('Z1-001', 1, 'DC', 120.00, 2, 0), ('Z1-002', 1, 'DC', 120.00, 2, 1),
('Z1-003', 1, 'DC', 60.00, 2, 0),  ('Z1-004', 1, 'AC', 7.00, 1, 0),
('Z1-005', 1, 'AC', 7.00, 1, 1),   ('Z1-006', 1, 'AC', 7.00, 2, 2),
('Z1-007', 1, 'DC', 180.00, 2, 0), ('Z1-008', 1, 'DC', 180.00, 2, 0),
('Z1-009', 1, 'AC', 11.00, 1, 0),  ('Z1-010', 1, 'AC', 11.00, 1, 3),
('Z2-001', 2, 'DC', 120.00, 2, 0), ('Z2-002', 2, 'DC', 120.00, 2, 1),
('Z2-003', 2, 'DC', 60.00, 2, 0),  ('Z2-004', 2, 'DC', 60.00, 2, 0),
('Z2-005', 2, 'AC', 7.00, 1, 0),   ('Z2-006', 2, 'AC', 7.00, 1, 1),
('Z2-007', 2, 'AC', 7.00, 1, 0),   ('Z2-008', 2, 'AC', 7.00, 2, 2),
('Z2-009', 2, 'DC', 240.00, 2, 0), ('Z2-010', 2, 'DC', 240.00, 2, 0),
('Z3-001', 3, 'DC', 60.00, 2, 0),  ('Z3-002', 3, 'DC', 60.00, 2, 0),
('Z3-003', 3, 'DC', 60.00, 2, 2),  ('Z3-004', 3, 'AC', 7.00, 1, 0),
('Z3-005', 3, 'AC', 7.00, 1, 0),   ('Z3-006', 3, 'AC', 7.00, 1, 3),
('Z3-007', 3, 'AC', 11.00, 1, 0),  ('Z3-008', 3, 'AC', 11.00, 1, 0),
('Z3-009', 3, 'DC', 120.00, 2, 0), ('Z3-010', 3, 'DC', 120.00, 2, 0);

-- 给部分设备补几条状态变更记录，看板统计要有历史才合理
INSERT INTO device_status_log (device_id, from_status, to_status, operator_id, remark, change_time) VALUES
(2, 0, 1, 2, '车主开始充电', NOW() - INTERVAL 2 HOUR),
(6, 0, 2, 2, '巡检发现充电模块异常', NOW() - INTERVAL 5 HOUR),
(10, 2, 3, 1, '通讯中断，标记离线', NOW() - INTERVAL 8 HOUR);

INSERT INTO eval (user_id, station_id, device_id, score, content, create_time) VALUES
(3, 1, 1, 5, '西门站位置好找，充电速度快', NOW() - INTERVAL 3 DAY),
(3, 2, 11, 4, '排队时间稍长，整体还可以', NOW() - INTERVAL 2 DAY),
(3, 1, 3, 3, '慢充桩只有一个枪口，周末紧张', NOW() - INTERVAL 1 DAY);

-- ============ 以下是完整项目补充的模拟数据 ============

-- 1) 峰谷电价方案：8:00-11:00 与 18:00-21:00 为峰，23:00-07:00 为谷
INSERT INTO price_plan (id, name, peak_start, peak_end, peak_price, flat_price, valley_price, service_fee, status) VALUES
(1, '标准峰谷电价', '08:00:00', '21:00:00', 1.25, 0.85, 0.45, 0.80, 1);

-- 2) 信用分变更记录（车主 li 的信用变化，可追溯）
INSERT INTO credit_log (user_id, change_val, before_val, after_val, reason, create_time) VALUES
(3, 0, 100, 100, '初始信用分', NOW() - INTERVAL 10 DAY),
(3, -5, 100, 95, '预约后超时未到站报到', NOW() - INTERVAL 4 DAY),
(3, 2, 95, 97, '完成充电并给出好评', NOW() - INTERVAL 2 DAY);

-- 3) 预约记录：1 条待签到、1 条已完成、1 条超时释放
INSERT INTO reservation (user_id, device_id, station_id, start_time, end_time, status, queue_no, create_time) VALUES
(3, 1, 1, NOW() + INTERVAL 1 HOUR, NOW() + INTERVAL 2 HOUR, 0, 1, NOW() - INTERVAL 10 MINUTE),
(3, 21, 3, NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 2 DAY + INTERVAL 1 HOUR, 2, 1, NOW() - INTERVAL 2 DAY),
(3, 11, 2, NOW() - INTERVAL 4 DAY, NOW() - INTERVAL 4 DAY + INTERVAL 1 HOUR, 3, 1, NOW() - INTERVAL 4 DAY);

-- 4) 充电订单：近 7 天，覆盖峰/平/谷三种时段，供看板统计充电量与收入
INSERT INTO charging_order (order_no, user_id, device_id, station_id, reservation_id, start_time, end_time, power_kwh, duration_min, elec_fee, service_fee, total_fee, price_type, status, pay_time, create_time) VALUES
('CO202612010001', 3, 1,  1, NULL, NOW() - INTERVAL 6 DAY, NOW() - INTERVAL 6 DAY + INTERVAL 55 MINUTE, 60.00, 55, 75.00, 48.00, 123.00, '峰', 2, NOW() - INTERVAL 6 DAY + INTERVAL 56 MINUTE, NOW() - INTERVAL 6 DAY),
('CO202612010002', 3, 21, 3, NULL, NOW() - INTERVAL 5 DAY, NOW() - INTERVAL 5 DAY + INTERVAL 70 MINUTE, 55.00, 70, 24.75, 44.00, 68.75, '谷', 2, NOW() - INTERVAL 5 DAY + INTERVAL 71 MINUTE, NOW() - INTERVAL 5 DAY),
('CO202612020003', 3, 11, 2, NULL, NOW() - INTERVAL 4 DAY, NOW() - INTERVAL 4 DAY + INTERVAL 40 MINUTE, 48.00, 40, 60.00, 38.40, 98.40, '峰', 2, NOW() - INTERVAL 4 DAY + INTERVAL 41 MINUTE, NOW() - INTERVAL 4 DAY),
('CO202612030004', 3, 3,  1, NULL, NOW() - INTERVAL 3 DAY, NOW() - INTERVAL 3 DAY + INTERVAL 90 MINUTE, 62.00, 90, 52.70, 49.60, 102.30, '平', 2, NOW() - INTERVAL 3 DAY + INTERVAL 91 MINUTE, NOW() - INTERVAL 3 DAY),
('CO202612040005', 3, 22, 3, NULL, NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 2 DAY + INTERVAL 35 MINUTE, 30.00, 35, 13.50, 24.00, 37.50, '谷', 2, NOW() - INTERVAL 2 DAY + INTERVAL 36 MINUTE, NOW() - INTERVAL 2 DAY),
('CO202612050006', 3, 12, 2, NULL, NOW() - INTERVAL 1 DAY, NOW() - INTERVAL 1 DAY + INTERVAL 60 MINUTE, 70.00, 60, 87.50, 56.00, 143.50, '峰', 1, NULL, NOW() - INTERVAL 1 DAY),
('CO202612050007', 3, 2,  1, NULL, NOW() - INTERVAL 3 HOUR, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 0, NULL, NOW() - INTERVAL 3 HOUR);

-- 5) 故障报修工单：待派单、处理中、已完成各一条
INSERT INTO fault_ticket (ticket_no, device_id, station_id, reporter_id, fault_type, description, status, handler_id, result, create_time, finish_time) VALUES
('FT20261205001', 6,  1, 3, '设备故障', '交流桩报 E03 通讯异常，无法启动', 0, NULL, NULL, NOW() - INTERVAL 1 DAY, NULL),
('FT20261205002', 18, 2, 3, '支付失败', '扫码后支付成功但桩未启动', 1, 2, NULL, NOW() - INTERVAL 2 DAY, NULL),
('FT20261205003', 10, 1, 2, '设备离线', '桩体离线，现场检查为网线松动', 2, 2, '重新插紧网线并重启桩体，已恢复正常', NOW() - INTERVAL 5 DAY, NOW() - INTERVAL 4 DAY);

-- 6) 操作审计日志
-- 审计日志中的账号统一脱敏存储
INSERT INTO sys_log (user_id, username, action, target, ip, create_time) VALUES
(1, 'adm***', '登录系统', '管理员登录', '127.0.0.1', NOW() - INTERVAL 2 HOUR),
(2, 'zha***', '变更设备状态', '设备 Z1-006 → 维护中', '127.0.0.1', NOW() - INTERVAL 5 HOUR),
(1, 'adm***', '导出报表', '设备清单导出', '127.0.0.1', NOW() - INTERVAL 1 DAY);

