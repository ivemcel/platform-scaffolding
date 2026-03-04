package com.example.platform.modules.user.controller;

import com.example.platform.core.result.Result;
import com.example.platform.core.utils.IdUtil;
import com.example.platform.modules.user.annotation.LoginIgnore;
import com.example.platform.modules.user.converter.UserConverter;
import com.example.platform.modules.user.entity.dto.*;
import com.example.platform.modules.user.entity.request.*;
import com.example.platform.modules.user.entity.vo.UserInfoVO;
import com.example.platform.modules.user.service.UserService;
import com.example.platform.core.utils.UserIdUtil;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * 该类是用户模块的控制器实体
 */
@RestController
@RequestMapping("user")
@Api(tags = "用户模块")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private UserConverter userConverter;

    @ApiOperation(value = "用户注册接口", notes = "该接口提供了用户注册的功能，实现了冥等性注册的逻辑，可以放心多并发调用")
    @LoginIgnore
    @PostMapping("register")
    public Result<Object> register(@Validated @RequestBody UserRegisterRequest userRegisterRequest) {
        UserRegisterDTO userRegisterDTO = userConverter.userRegisterRequest2UserRegisterDTO(userRegisterRequest);
        Long userId = userService.register(userRegisterDTO);
        return Result.success(IdUtil.encrypt(userId));
    }

    @ApiOperation(
            value = "用户登录接口",
            notes = "该接口提供了用户登录的功能，成功登陆之后，会返回有时效性的accessToken供后续服务使用",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @LoginIgnore
    @PostMapping("login")
    public Result<Object> login(@Validated @RequestBody UserLoginRequest userLoginRequest) {
        UserLoginDTO userLoginDTO = userConverter.userLoginRequest2UserLoginDTO(userLoginRequest);
        String accessToken = userService.login(userLoginDTO);
        return Result.success(accessToken);
    }

    @ApiOperation(
            value = "用户忘记密码-校验用户名",
            notes = "该接口提供了用户忘记密码-校验用户名的功能",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @LoginIgnore
    @PostMapping("username/check")
    public Result<Object> checkUserName(@Validated @RequestBody CheckUserNameRequest checkUserNameRequest) {
        CheckUserNameDTO checkUserNameDTO = userConverter.checkUserNameRequest2CheckUserNameDTO(checkUserNameRequest);
        String question = userService.checkUserName(checkUserNameDTO);
        return Result.success(question);
    }

    @ApiOperation(
            value = "用户登出接口",
            notes = "该接口提供了用户登出的功能",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @PostMapping("exit")
    public Result<Void> exit() {
        userService.exit(UserIdUtil.get());
        return Result.success();
    }

    @ApiOperation(
            value = "用户忘记密码-校验密保答案",
            notes = "该接口提供了用户忘记密码-校验密保答案的功能",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @LoginIgnore
    @PostMapping("answer/check")
    public Result checkAnswer(@Validated @RequestBody CheckAnswerRequest checkAnswerRequest) {
        CheckAnswerDTO checkAnswerDTO = userConverter.checkAnswerRequest2CheckAnswerDTO(checkAnswerRequest);
        String token = userService.checkAnswer(checkAnswerDTO);
        return Result.success(token);
    }

    @ApiOperation(
            value = "用户忘记密码-重置新密码",
            notes = "该接口提供了用户忘记密码-重置新密码的功能",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @PostMapping("password/reset")
    @LoginIgnore
    public Result<Object> resetPassword(@Validated @RequestBody ResetPasswordRequest resetPasswordRequest) {
        ResetPasswordDTO resetPasswordContext = userConverter.resetPasswordRequest2ResetPasswordDTO(resetPasswordRequest);
        userService.resetPassword(resetPasswordContext);
        return Result.success();
    }

    @ApiOperation(
            value = "用户在线修改密码",
            notes = "该接口提供了用户在线修改密码的功能",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @PostMapping("password/change")
    public Result<Void> changePassword(@Validated @RequestBody ChangePasswordRequest changePasswordRequest) {
        ChangePasswordDTO changePasswordContext = userConverter.changePasswordRequest2ChangePasswordDTO(changePasswordRequest);
        changePasswordContext.setUserId(UserIdUtil.get());
        userService.changePassword(changePasswordContext);
        return Result.success();
    }

    @ApiOperation(
            value = "查询登录用户的基本信息",
            notes = "该接口提供了查询登录用户的基本信息的功能",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @GetMapping("/")
    public Result<UserInfoVO> info() {
        UserInfoVO userInfoVO = userService.info(UserIdUtil.get());
        return Result.success(userInfoVO);
    }


}
