package com.cpsharing.mapper;

import com.cpsharing.entity.SysUser;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface UserMapper {
    SysUser selectByUsername(@Param("username") String username);

    SysUser selectById(@Param("id") Long id);

    List<SysUser> selectAll();

    int updatePassword(@Param("id") Long id, @Param("password") String password);

    /** 登录失败次数 +1，返回新次数 */
    int incrLoginFail(@Param("username") String username);

    Integer loginFailCount(@Param("username") String username);

    int resetLoginFail(@Param("username") String username);

    int lockAccount(@Param("username") String username);

    int insert(@Param("username") String username, @Param("password") String password,
               @Param("realName") String realName, @Param("phone") String phone,
               @Param("role") String role, @Param("stationId") Long stationId);
}
