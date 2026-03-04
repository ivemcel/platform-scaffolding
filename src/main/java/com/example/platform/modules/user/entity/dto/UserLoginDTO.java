package com.example.platform.modules.user.entity.dto;

import com.example.platform.modules.user.entity.dos.User;
import lombok.Data;

import java.io.Serializable;

/**
 * 用户登录业务的上下文实体对象
 */
@Data
public class UserLoginDTO implements Serializable {

    private static final long serialVersionUID = -3754570303177237029L;

    /**
     * 用户名
     */
    private String userName;

    /**
     * 密码
     */
    private String password;

    /**
     * 用户实体对象
     */
    private User entity;

    /**
     * 登陆成功之后的凭证信息
     */
    private String accessToken;

}
