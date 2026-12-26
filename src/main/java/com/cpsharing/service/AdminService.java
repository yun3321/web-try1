package com.cpsharing.service;

import com.cpsharing.common.BizException;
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
import java.util.regex.Pattern;

/** 系统管理：电价参数、用户管理、操作日志 */
@Service
public class AdminService {

    /** 手机号脱敏：138****0003 */
    private static final Pattern PHONE = Pattern.compile("(\\d{3})\\d{4}(\\d{4})");
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z][A-Za-z0-9_]{3,19}$");
    private static final Pattern PASSWORD_PATTERN = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z0-9_@.*#]{6,20}$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");

    private final PricePlanMapper pricePlanMapper;
    private final UserMapper userMapper;
    private final SysLogMapper sysLogMapper;
    private final StationMapper stationMapper;

    public AdminService(PricePlanMapper pricePlanMapper, UserMapper userMapper,
                        SysLogMapper sysLogMapper, StationMapper stationMapper) {
        this.pricePlanMapper = pricePlanMapper;
        this.userMapper = userMapper;
        this.sysLogMapper = sysLogMapper;
        this.stationMapper = stationMapper;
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
        if (plan.getPeakStart() == null || plan.getPeakStart().isEmpty()) {
            plan.setPeakStart("08:00:00");
        }
        if (plan.getPeakEnd() == null || plan.getPeakEnd().isEmpty()) {
            plan.setPeakEnd("21:00:00");
        }
        if (plan.getName() == null || plan.getName().isEmpty()) {
            plan.setName("标准峰谷电价");
        }
        pricePlanMapper.update(plan);
        sysLogMapper.insert(opId, "admin", "修改电价方案", plan.getName(), ip);
    }

    /** 用户列表：手机号脱敏后返回，避免敏感信息外泄 */
    public List<SysUser> users() {
        List<SysUser> list = userMapper.selectAll();
        for (SysUser u : list) {
            u.setPhone(maskPhone(u.getPhone()));
            u.setPassword(null);
        }
        return list;
    }

    /** 用户列表：按关键字 / 角色 / 状态筛选 */
    public List<SysUser> users(String keyword, String role, Integer status) {
        List<SysUser> all = users();
        if (all == null) {
            return List.of();
        }
        String kw = keyword == null ? "" : keyword.trim();
        return all.stream().filter(u -> {
            if (!kw.isEmpty()) {
                boolean hit = (u.getUsername() != null && u.getUsername().contains(kw))
                        || (u.getRealName() != null && u.getRealName().contains(kw))
                        || (u.getPhone() != null && u.getPhone().contains(kw));
                if (!hit) return false;
            }
            if (role != null && !role.isEmpty() && !role.equals(u.getRole())) return false;
            if (status != null && (u.getStatus() == null || !u.getStatus().equals(status))) return false;
            return true;
        }).toList();
    }

    public List<Map<String, Object>> logs(int limit) {
        return sysLogMapper.selectAll(limit <= 0 ? 100 : limit);
    }

    public List<Map<String, Object>> logs(String keyword, String username, int limit) {
        int lim = limit <= 0 ? 100 : Math.min(limit, 500);
        if ((keyword == null || keyword.isEmpty()) && (username == null || username.isEmpty())) {
            return sysLogMapper.selectAll(lim);
        }
        return sysLogMapper.selectFiltered(keyword, username, lim);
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
        if (!PASSWORD_PATTERN.matcher(password).matches()) {
            throw new BizException("密码须为 6-20 位，且同时包含字母和数字");
        }
        if (realName.isEmpty()) {
            throw new BizException("请填写姓名");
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
        user.setPassword(AuthService.hashPassword(password));
        user.setRealName(realName);
        user.setPhone(phone.isEmpty() ? null : phone);
        user.setRole(role);
        user.setStationId("STATION_ADMIN".equals(role) ? req.getStationId() : null);
        user.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        userMapper.insertUser(user);
        sysLogMapper.insert(opId, "admin", "新建用户", username, ip);
        SysUser saved = userMapper.selectById(user.getId());
        if (saved != null) {
            saved.setPhone(maskPhone(saved.getPhone()));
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
        if (!"PLATFORM_ADMIN".equals(role) && !"STATION_ADMIN".equals(role) && !"DRIVER".equals(role)) {
            throw new BizException("角色不合法");
        }
        if (!phone.isEmpty() && !PHONE_PATTERN.matcher(phone).matches()) {
            throw new BizException("手机号格式不正确");
        }
        if ("STATION_ADMIN".equals(role)) {
            Long sid = req.getStationId() == null ? old.getStationId() : req.getStationId();
            if (sid == null) throw new BizException("站点管理员必须指定所属站点");
            if (stationMapper.selectById(sid) == null) throw new BizException("所属站点不存在");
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
        update.setStationId("STATION_ADMIN".equals(role) ? req.getStationId() : null);
        userMapper.updateUser(update);
        sysLogMapper.insert(opId, "admin", "修改用户", old.getUsername(), ip);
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
        sysLogMapper.insert(opId, "admin", status == 1 ? "启用用户" : "禁用用户", u.getUsername(), ip);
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
        sysLogMapper.insert(opId, "admin", "删除用户", u.getUsername(), ip);
    }

    /** 重置用户密码 */
    public void resetPassword(Long id, String newPassword, Long opId, String ip) {
        if (id == null) throw new BizException("缺少用户编号");
        SysUser u = userMapper.selectById(id);
        if (u == null) throw new BizException(404, "用户不存在");
        if (newPassword == null || !PASSWORD_PATTERN.matcher(newPassword).matches()) {
            throw new BizException("新密码须为 6-20 位，且同时包含字母和数字");
        }
        userMapper.updatePassword(id, AuthService.hashPassword(newPassword));
        userMapper.resetLoginFail(u.getUsername());
        sysLogMapper.insert(opId, "admin", "重置密码", u.getUsername(), ip);
    }
}
