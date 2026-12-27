package com.cpsharing.mapper;

import com.cpsharing.entity.SysUser;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface UserMapper {
    SysUser selectByUsername(@Param("username") String username);

    SysUser selectById(@Param("id") Long id);

    /** 用户列表（带所属站点名称） */
    List<SysUser> selectAll();

    int updatePassword(@Param("id") Long id, @Param("password") String password);

    /** 登录失败次数 +1，返回新次数 */
    int incrLoginFail(@Param("username") String username);

    Integer loginFailCount(@Param("username") String username);

    int resetLoginFail(@Param("username") String username);

    int lockAccount(@Param("username") String username);

    int insert(@Param("username") String username, @Param("password") String password,
               @Param("realName") String realName, @Param("nickname") String nickname,
               @Param("phone") String phone, @Param("role") String role,
               @Param("stationId") Long stationId);

    /** 新增用户（返回自增主键，供管理员建号） */
    int insertUser(SysUser user);

    /** 修改用户资料 / 角色 / 所属站点 */
    int updateUser(SysUser user);

    /** 启用 / 禁用账号 */
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    /** 用户本人修改昵称 / 真实姓名 / 手机号 */
    int updateProfile(@Param("id") Long id, @Param("nickname") String nickname,
                      @Param("realName") String realName, @Param("phone") String phone);

    /** 设置或清除头像文件名 */
    int updateAvatar(@Param("id") Long id, @Param("avatar") String avatar);

    /** 登录成功：记录最近登录时间/IP 并清空失败锁定状态 */
    int recordLogin(@Param("username") String username, @Param("ip") String ip);

    /** 递增会话版本，使该用户所有旧会话失效（改密/改角色） */
    int bumpSessionVersion(@Param("id") Long id);

    /** 删除账号（仅允许非当前登录人、非最后一个平台管理员） */
    int deleteUser(@Param("id") Long id);

    /** 指定站点下的管理员数量（用于删除站点前校验） */
    int countStationAdmins(@Param("stationId") Long stationId);

    /** 账号总数 */
    int countAll();
}
