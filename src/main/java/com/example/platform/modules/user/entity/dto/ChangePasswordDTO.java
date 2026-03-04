package com.example.platform.modules.user.entity.dto;

import com.example.platform.modules.user.entity.dos.User;
import lombok.Data;

import java.io.Serializable;

/**
 * 用户在线修改密码上下文信息实体
 */
@Data
public class ChangePasswordDTO implements Serializable {

    private static final long serialVersionUID = 1133132156389493020L;
    /**
     * 当前登录的用户ID
     */
    private Long userId;

    /**
     * 旧密码
     */
    private String oldPassword;

    /**
     * 新密码
     */
    private String newPassword;

    /**
     * 当前登录用户的实体信息
     */
    private User entity;

}
