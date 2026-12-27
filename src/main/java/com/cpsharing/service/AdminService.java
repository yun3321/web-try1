package com.cpsharing.service;

import com.cpsharing.common.BizException;
import com.cpsharing.common.security.AuditService;
import com.cpsharing.common.security.PasswordService;
import com.cpsharing.common.security.SecurityUtils;
import com.cpsharing.common.security.ValidationUtil;
import com.cpsharing.dto.UserRequest;
import com.cpsharing.entity.PricePlan;
import com.cpsharing.entity.SysUser;
import com.cpsharing.mapper.PricePlanMapper;
import com.cpsharing.mapper.StationMapper;
import com.cpsharing.mapper.SysLogMapper;
import com.cpsharing.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/** 系统管理：电价参数、用户管理、操作日志（所有关键操作写入脱敏审计日志） */
@Service
public class AdminService {

    /** 手机号脱敏：138****0003 */
    private static final Pattern PHONE = Pattern.compile("(\\d{3})\\d{4}(\\d{4})");
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z][A-Za-z0-9_]{3,19}$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");

    private final PricePlanMapper pricePlanMapper;
    private final UserMapper userMapper;
    private final SysLogMapper sysLogMapper;
    private final StationMapper stationMapper;
    private final PasswordService passwordService;
    private final AuditService auditService;

    public AdminService(PricePlanMapper pricePlanMapper, UserMapper userMapper,
                        SysLogMapper sysLogMapper, StationMapper stationMapper,
                        PasswordService passwordService, AuditService auditService) {
        this.pricePlanMapper = pricePlanMapper;
        this.userMapper = userMapper;
        this.sysLogMapper = sysLogMapper;
        this.stationMapper = stationMapper;
        this.passwordService = passwordService;
        this.auditService = auditService;
    }

    public static String maskPhone(String phone) {
        if (phone == null || phone.length() != 11) return phone;
        return PHONE.matcher(phone).replaceAll("$1****$2");
    }

    public PricePlan pricePlan() {
        return pricePlanMapper.selectActive();
    }

    public void savePricePlan(PricePlan plan, Long opId, String ip) {
        if (plan == null) {
            throw new BizException("电价方案不能为空");
        }
        if (plan.getPeakPrice() == null || plan.getFlatPrice() == null || plan.getValleyPrice() == null) {
            throw new BizException("请填写完整的电价");
        }
        if (plan.getPeakPrice().signum() < 0 || plan.getValleyPrice().signum() < 0
                || plan.getFlatPrice().signum() < 0) {
            throw new BizException("电价不能为负数");
        }
        if (plan.getPeakPrice().compareTo(new BigDecimal("100")) > 0
                || plan.getFlatPrice().compareTo(new BigDecimal("100")) > 0
                || plan.getValleyPrice().compareTo(new BigDecimal("100")) > 0) {
            throw new BizException("电价数值异常，请填写 0~100 之间的数值");
        }
        if (plan.getServiceFee() == null) {
            plan.setServiceFee(new BigDecimal("0.80"));
        }
        if (plan.getServiceFee().signum() < 0) {
            throw new BizException("服务费不能为负数");
        }
        if (plan.getServiceFee().compareTo(new BigDecimal("100")) > 0) {
            throw new BizException("服务费数值异常，请填写 0~100 之间的数值");
        }
        if (plan.getPeakStart() == null || plan.getPeakStart().isEmpty()) {
            plan.setPeakStart("08:00:00");
        }
        if (plan.getPeakEnd() == null || plan.getPeakEnd().isEmpty()) {
            plan.setPeakEnd("21:00:00");
        }
        if (plan.getName() == null || plan.getName().isEmpty()) {
            plan.setName("标准峰谷电价");
        }
        if (plan.getName().length() > 50) {
            throw new BizException("方案名称不能超过 50 个字");
        }
        pricePlanMapper.update(plan);
        audit(opId, "修改电价方案", plan.getName(), ip);
    }

    /** 用户列表：手机号、姓名脱敏后返回，密码哈希不下发，避免敏感信息外泄 */
    public List<SysUser> users() {
        List<SysUser> list = userMapper.selectAll();
        for (SysUser u : list) {
            u.setPhone(maskPhone(u.getPhone()));
            u.setRealName(SecurityUtils.maskName(u.getRealName()));
            u.setPassword(null);
        }
        return list;
    }

    /** 用户列表：按关键字 / 角色 / 状态筛选（先用原始数据匹配，再脱敏返回，保证按姓名/手机号搜索仍然可用） */
    public List<SysUser> users(String keyword, String role, Integer status) {
        List<SysUser> all = userMapper.selectAll();
        if (all == null) {
            return List.of();
        }
        String kw = keyword == null ? "" : keyword.trim();
        List<SysUser> filtered = all.stream().filter(u -> {
            if (!kw.isEmpty()) {
                boolean hit = (u.getUsername() != null && u.getUsername().contains(kw))
                        || (u.getNickname() != null && u.getNickname().contains(kw))
                        || (u.getRealName() != null && u.getRealName().contains(kw))
                        || (u.getPhone() != null && u.getPhone().contains(kw));
                if (!hit) return false;
            }
            if (role != null && !role.isEmpty() && !role.equals(u.getRole())) return false;
            if (status != null && (u.getStatus() == null || !u.getStatus().equals(status))) return false;
            return true;
        }).toList();
        for (SysUser u : filtered) {
            u.setPhone(maskPhone(u.getPhone()));
            u.setRealName(SecurityUtils.maskName(u.getRealName()));
            u.setPassword(null);
        }
        return filtered;
    }

    /**
     * 编辑用户前获取原始资料：仅平台管理员可访问。
     * 列表中姓名与手机号已脱敏，编辑弹窗需要原始姓名才能保存修改；
     * 手机号仍按脱敏值返回（页面按“留空不修改”处理）。
     */
    public SysUser userDetail(Long id) {
        if (id == null) throw new BizException("缺少用户编号");
        SysUser u = userMapper.selectById(id);
        if (u == null) throw new BizException(404, "用户不存在");
        u.setPassword(null);
        u.setPhone(maskPhone(u.getPhone()));
        return u;
    }

    public List<Map<String, Object>> logs(int limit) {
        return maskLogs(sysLogMapper.selectAll(limit <= 0 ? 100 : limit));
    }

    public List<Map<String, Object>> logs(String keyword, String username, int limit) {
        int lim = limit <= 0 ? 100 : Math.min(limit, 500);
        // 日志中的操作人已脱敏存储；按完整账号筛选时先转换为脱敏形式，
        // 按前 3 位短关键字筛选则保持原样，保证原有“按操作人筛选”功能仍然可用。
        String userQuery = username == null ? null : username.trim();
        if (userQuery != null && userQuery.length() > 3) {
            userQuery = SecurityUtils.maskAccount(userQuery);
        }
        if ((keyword == null || keyword.isEmpty())
                && (userQuery == null || userQuery.isEmpty())) {
            return maskLogs(sysLogMapper.selectAll(lim));
        }
        return maskLogs(sysLogMapper.selectFiltered(keyword, userQuery, lim));
    }

    /** 兼容历史日志：即使库里存有完整操作人账号，返回前也统一脱敏 */
    private List<Map<String, Object>> maskLogs(List<Map<String, Object>> rows) {
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                Object username = row.get("username");
                if (username != null) {
                    row.put("username", SecurityUtils.maskAccount(String.valueOf(username)));
                }
            }
        }
        return rows;
    }

    /** 新建用户：平台管理员可以创建站管/车主等账号 */
    public SysUser createUser(UserRequest req, Long opId, String ip) {
        if (req == null) throw new BizException("用户信息不能为空");
        String username = req.getUsername() == null ? "" : req.getUsername().trim();
        String password = req.getPassword() == null ? "" : req.getPassword();
        String realName = req.getRealName() == null ? "" : req.getRealName().trim();
        String phone = req.getPhone() == null ? "" : req.getPhone().trim();
        String role = req.getRole() == null || req.getRole().isEmpty() ? "DRIVER" : req.getRole().trim();
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            throw new BizException("账号须以字母开头，4-20 位字母、数字或下划线");
        }
        ValidationUtil.checkPassword(password);
        if (realName.isEmpty()) {
            throw new BizException("请填写姓名");
        }
        if (realName.length() > 50) {
            throw new BizException("姓名不能超过 50 个字");
        }
        if (!phone.isEmpty() && !PHONE_PATTERN.matcher(phone).matches()) {
            throw new BizException("手机号格式不正确");
        }
        if (!"PLATFORM_ADMIN".equals(role) && !"STATION_ADMIN".equals(role) && !"DRIVER".equals(role)) {
            throw new BizException("角色不合法");
        }
        if ("STATION_ADMIN".equals(role) && req.getStationId() == null) {
            throw new BizException("站点管理员必须指定所属站点");
        }
        if (req.getStationId() != null && stationMapper.selectById(req.getStationId()) == null) {
            throw new BizException("所属站点不存在");
        }
        if (userMapper.selectByUsername(username) != null) {
            throw new BizException("账号已存在，请更换账号");
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(passwordService.encode(password));
        user.setRealName(realName);
        user.setNickname(realName);
        user.setPhone(phone.isEmpty() ? null : phone);
        user.setRole(role);
        user.setStationId("STATION_ADMIN".equals(role) ? req.getStationId() : null);
        user.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        userMapper.insertUser(user);
        audit(opId, "新建用户", SecurityUtils.maskAccount(username), ip);
        SysUser saved = userMapper.selectById(user.getId());
        if (saved != null) {
            saved.setPhone(maskPhone(saved.getPhone()));
            saved.setRealName(SecurityUtils.maskName(saved.getRealName()));
            saved.setPassword(null);
        }
        return saved;
    }

    /** 修改用户资料 / 角色 / 所属站点 */
    public void updateUser(Long id, UserRequest req, Long opId, String ip) {
        if (id == null) throw new BizException("缺少用户编号");
        SysUser old = userMapper.selectById(id);
        if (old == null) throw new BizException(404, "用户不存在");
        if (req == null) throw new BizException("用户信息不能为空");
        String realName = req.getRealName() == null || req.getRealName().trim().isEmpty()
                ? old.getRealName() : req.getRealName().trim();
        String phone = req.getPhone() == null ? old.getPhone() : req.getPhone().trim();
        String role = req.getRole() == null || req.getRole().isEmpty() ? old.getRole() : req.getRole().trim();
        if (realName.length() > 50) {
            throw new BizException("姓名不能超过 50 个字");
        }
        if (!"PLATFORM_ADMIN".equals(role) && !"STATION_ADMIN".equals(role) && !"DRIVER".equals(role)) {
            throw new BizException("角色不合法");
        }
        if (!phone.isEmpty() && !PHONE_PATTERN.matcher(phone).matches()) {
            throw new BizException("手机号格式不正确");
        }
        Long newStationId = "STATION_ADMIN".equals(role)
                ? (req.getStationId() == null ? old.getStationId() : req.getStationId()) : null;
        if ("STATION_ADMIN".equals(role)) {
            if (newStationId == null) throw new BizException("站点管理员必须指定所属站点");
            if (stationMapper.selectById(newStationId) == null) throw new BizException("所属站点不存在");
        }
        if ("PLATFORM_ADMIN".equals(old.getRole()) && !"PLATFORM_ADMIN".equals(role)) {
            long admins = users().stream().filter(u -> "PLATFORM_ADMIN".equals(u.getRole())).count();
            if (admins <= 1) {
                throw new BizException("至少保留一个平台管理员账号");
            }
        }
        SysUser update = new SysUser();
        update.setId(id);
        update.setRealName(realName);
        update.setPhone(phone.isEmpty() ? null : phone);
        update.setRole(role);
        update.setStationId(newStationId);
        userMapper.updateUser(update);
        // 角色或所属站点变化后，该用户旧会话中的权限快照不再可信，强制重新登录
        if (!Objects.equals(old.getRole(), role) || !Objects.equals(old.getStationId(), newStationId)) {
            userMapper.bumpSessionVersion(id);
        }
        audit(opId, "修改用户", SecurityUtils.maskAccount(old.getUsername()), ip);
    }

    /** 启用 / 禁用账号 */
    public void changeUserStatus(Long id, Integer status, Long opId, String ip) {
        if (id == null) throw new BizException("缺少用户编号");
        if (status == null || (status != 0 && status != 1)) {
            throw new BizException("状态只能是 1（正常）或 0（禁用）");
        }
        SysUser u = userMapper.selectById(id);
        if (u == null) throw new BizException(404, "用户不存在");
        if (id.equals(opId) && status == 0) {
            throw new BizException("不能禁用当前登录的账号");
        }
        if (status == 0 && "PLATFORM_ADMIN".equals(u.getRole())) {
            long admins = users().stream()
                    .filter(x -> "PLATFORM_ADMIN".equals(x.getRole()) && x.getStatus() != null && x.getStatus() == 1)
                    .count();
            if (admins <= 1) {
                throw new BizException("至少保留一个可用的平台管理员账号");
            }
        }
        userMapper.updateStatus(id, status);
        audit(opId, status == 1 ? "启用用户" : "禁用用户",
                SecurityUtils.maskAccount(u.getUsername()), ip);
    }

    /** 删除账号 */
    public void deleteUser(Long id, Long opId, String ip) {
        if (id == null) throw new BizException("缺少用户编号");
        SysUser u = userMapper.selectById(id);
        if (u == null) throw new BizException(404, "用户不存在");
        if (id.equals(opId)) throw new BizException("不能删除当前登录的账号");
        if ("PLATFORM_ADMIN".equals(u.getRole())) {
            long admins = users().stream().filter(x -> "PLATFORM_ADMIN".equals(x.getRole())).count();
            if (admins <= 1) throw new BizException("至少保留一个平台管理员账号");
        }
        userMapper.deleteUser(id);
        audit(opId, "删除用户", SecurityUtils.maskAccount(u.getUsername()), ip);
    }

    /** 重置用户密码：新密码同样以 BCrypt 加盐哈希入库 */
    public void resetPassword(Long id, String newPassword, Long opId, String ip) {
        if (id == null) throw new BizException("缺少用户编号");
        SysUser u = userMapper.selectById(id);
        if (u == null) throw new BizException(404, "用户不存在");
        ValidationUtil.checkPassword(newPassword);
        userMapper.updatePassword(id, passwordService.encode(newPassword));
        userMapper.resetLoginFail(u.getUsername());
        // 管理员重置密码后，该用户所有已登录设备立即失效
        userMapper.bumpSessionVersion(id);
        audit(opId, "重置密码", SecurityUtils.maskAccount(u.getUsername()), ip);
    }

    /** 审计日志：操作人账号统一脱敏后入库，避免日志泄露完整账号 */
    private void audit(Long opId, String action, String target, String ip) {
        String username = null;
        if (opId != null) {
            SysUser op = userMapper.selectById(opId);
            if (op != null) username = op.getUsername();
        }
        auditService.log(opId, username, action, target, ip);
    }
}
