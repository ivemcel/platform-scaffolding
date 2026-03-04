package com.example.platform.modules.user.mapper;

import com.example.platform.modules.user.entity.dos.User;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface UserMapper extends SqlBaseMapper<User> {
    List<User> selectAll();

    /**
     * 通过用户名称查询用户设置的密保问题
     *
     * @param username
     * @return
     */
    String selectQuestionByUserName(@Param("username") String username);
}