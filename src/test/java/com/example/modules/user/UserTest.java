package com.example.modules.user;

import cn.hutool.core.lang.Assert;
import com.example.platform.PlatformApplication;
import com.example.platform.core.exception.GlobalException;
import com.example.platform.core.utils.JwtUtil;
import com.example.platform.modules.user.constants.UserConstant;
import com.example.platform.modules.user.entity.dto.*;
import com.example.platform.modules.user.entity.vo.UserInfoVO;
import com.example.platform.modules.user.service.UserService;
import org.apache.commons.lang3.StringUtils;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;

/**
 * 用户模块单元测试类
 */
@RunWith(SpringJUnit4ClassRunner.class)
@SpringBootTest(classes = PlatformApplication.class)
@Transactional  //@Transactional和@Rollback()默认true，表示回滚事务
@Rollback(value = true) //@Transactional，@Rollback(false)，用来提交事务
public class UserTest {

    @Autowired
    private UserService userService;

    /**
     * 测试成功注册用户信息
     */
    @Test
    public void testRegisterUser() {
        UserRegisterDTO context = createUserRegisterDTO();
        Long register = userService.register(context);
        Assert.isTrue(register.longValue() > 0L);
    }

    /**
     * 测试重复用户名称注册幂等
     */
    //@Test(expected = GlobalException.class)
    @Test
    public void testRegisterDuplicateUserName() {
        UserRegisterDTO context = createUserRegisterDTO();
        Long register = userService.register(context);
        Assert.isTrue(register.longValue() > 0L);
        userService.register(context);
    }

    /* 测试登录接口，一共三种情况，登录成功，登录失败用户名不正确，登录失败密码不正确*/
    /**
     * 测试登陆成功
     */
    @Test
    public void loginSuccess() {
        UserRegisterDTO context = createUserRegisterDTO();
        Long register = userService.register(context);
        Assert.isTrue(register.longValue() > 0L);

        UserLoginDTO userLoginDTO = createUserLoginDTO();
        String accessToken = userService.login(userLoginDTO);

        Assert.isTrue(StringUtils.isNotBlank(accessToken));
    }

    /**
     * 测试登录失败：用户名不正确
     */
    @Test(expected = GlobalException.class)
    public void wrongUsername() {
        UserRegisterDTO context = createUserRegisterDTO();
        Long register = userService.register(context);
        Assert.isTrue(register.longValue() > 0L);

        UserLoginDTO userLoginContext = createUserLoginDTO();
        userLoginContext.setUserName(userLoginContext.getUserName() + "_change");
        userService.login(userLoginContext);
    }

    /**
     * 测试登录失败：密码不正确
     */
    @Test(expected = GlobalException.class)
    public void wrongPassword() {
        UserRegisterDTO context = createUserRegisterDTO();
        Long register = userService.register(context);
        Assert.isTrue(register.longValue() > 0L);

        UserLoginDTO userLoginContext = createUserLoginDTO();
        userLoginContext.setPassword(userLoginContext.getPassword() + "_change");
        userService.login(userLoginContext);
    }

    /**
     * 用户成功登出
     */
    @Test
    public void exitSuccess() {
        UserRegisterDTO context = createUserRegisterDTO();
        Long register = userService.register(context);
        Assert.isTrue(register.longValue() > 0L);

        UserLoginDTO userLoginContext = createUserLoginDTO();
        String accessToken = userService.login(userLoginContext);
        Assert.isTrue(StringUtils.isNotBlank(accessToken));

        Long userId = (Long) JwtUtil.analyzeToken(accessToken, UserConstant.LOGIN_USER_ID);
        userService.exit(userId);
    }

    /**
     * 校验用户名称通过
     */
    @Test
    public void checkUsernameSuccess() {
        UserRegisterDTO context = createUserRegisterDTO();
        Long register = userService.register(context);
        Assert.isTrue(register.longValue() > 0L);

        CheckUserNameDTO checkUsernameContext = new CheckUserNameDTO();
        checkUsernameContext.setUserName(USERNAME);
        String question = userService.checkUserName(checkUsernameContext);
        Assert.isTrue(StringUtils.isNotBlank(question));
    }

    /**
     * 校验用户名称失败-没有查询到该用户
     */
    @Test(expected = GlobalException.class)
    public void checkUsernameNotExist() {
        UserRegisterDTO context = createUserRegisterDTO();
        Long register = userService.register(context);
        Assert.isTrue(register.longValue() > 0L);

        CheckUserNameDTO checkUsernameContext = new CheckUserNameDTO();
        checkUsernameContext.setUserName(USERNAME + "_change");
        userService.checkUserName(checkUsernameContext);
    }

    /**
     * 校验用户密保问题答案通过
     */
    @Test
    public void checkAnswerSuccess() {
        UserRegisterDTO context = createUserRegisterDTO();
        Long register = userService.register(context);
        Assert.isTrue(register.longValue() > 0L);

        CheckAnswerDTO checkAnswerContext = new CheckAnswerDTO();
        checkAnswerContext.setUserName(USERNAME);
        checkAnswerContext.setQuestion(QUESTION);
        checkAnswerContext.setAnswer(ANSWER);

        String token = userService.checkAnswer(checkAnswerContext);

        Assert.isTrue(StringUtils.isNotBlank(token));
    }

    /**
     * 校验用户密保问题答案失败
     */
    @Test(expected = GlobalException.class)
    public void checkAnswerFail() {
        UserRegisterDTO context = createUserRegisterDTO();
        Long register = userService.register(context);
        Assert.isTrue(register.longValue() > 0L);

        CheckAnswerDTO checkAnswerDTO = new CheckAnswerDTO();
        checkAnswerDTO.setUserName(USERNAME);
        checkAnswerDTO.setQuestion(QUESTION);
        checkAnswerDTO.setAnswer(ANSWER + "_change");

        userService.checkAnswer(checkAnswerDTO);
    }

    /**
     * 正常重置用户密码
     */
    @Test
    public void resetPasswordSuccess() {
        UserRegisterDTO context = createUserRegisterDTO();
        Long register = userService.register(context);
        Assert.isTrue(register.longValue() > 0L);

        CheckAnswerDTO checkAnswerDTO = new CheckAnswerDTO();
        checkAnswerDTO.setUserName(USERNAME);
        checkAnswerDTO.setQuestion(QUESTION);
        checkAnswerDTO.setAnswer(ANSWER);

        String token = userService.checkAnswer(checkAnswerDTO);

        Assert.isTrue(StringUtils.isNotBlank(token));

        ResetPasswordDTO resetPasswordDTO = new ResetPasswordDTO();
        resetPasswordDTO.setUserName(USERNAME);
        resetPasswordDTO.setPassword(PASSWORD + "_change");
        resetPasswordDTO.setToken(token);

        userService.resetPassword(resetPasswordDTO);
    }

    /**
     * 用户重置密码失败-token异常
     */
    @Test(expected = GlobalException.class)
    public void resetPasswordTokenError() {
        UserRegisterDTO context = createUserRegisterDTO();
        Long register = userService.register(context);
        Assert.isTrue(register.longValue() > 0L);

        CheckAnswerDTO checkAnswerDTO = new CheckAnswerDTO();
        checkAnswerDTO.setUserName(USERNAME);
        checkAnswerDTO.setQuestion(QUESTION);
        checkAnswerDTO.setAnswer(ANSWER);

        String token = userService.checkAnswer(checkAnswerDTO);

        Assert.isTrue(StringUtils.isNotBlank(token));

        ResetPasswordDTO resetPasswordDTO = new ResetPasswordDTO();
        resetPasswordDTO.setUserName(USERNAME);
        resetPasswordDTO.setPassword(PASSWORD + "_change");
        resetPasswordDTO.setToken(token + "_change"); // 设置非法token

        userService.resetPassword(resetPasswordDTO);
    }

    /**
     * 正常在线修改密码
     */
    @Test
    public void changePasswordSuccess() {
        UserRegisterDTO context = createUserRegisterDTO();
        Long register = userService.register(context);
        Assert.isTrue(register.longValue() > 0L);

        ChangePasswordDTO changePasswordDTO = new ChangePasswordDTO();

        changePasswordDTO.setUserId(register);
        changePasswordDTO.setOldPassword(PASSWORD);
        changePasswordDTO.setNewPassword(PASSWORD + "_change");

        userService.changePassword(changePasswordDTO);
    }

    /**
     * 修改密码失败-旧密码错误
     */
    @Test(expected = GlobalException.class)
    public void changePasswordFailByWrongOldPassword() {
        UserRegisterDTO context = createUserRegisterDTO();
        Long register = userService.register(context);
        Assert.isTrue(register.longValue() > 0L);

        ChangePasswordDTO changePasswordContext = new ChangePasswordDTO();

        changePasswordContext.setUserId(register);
        changePasswordContext.setOldPassword(PASSWORD + "_change");
        changePasswordContext.setNewPassword(PASSWORD + "_change");

        userService.changePassword(changePasswordContext);
    }

    @Test
    public void testQueryUserInfo() {
        UserRegisterDTO context = createUserRegisterDTO();
        Long register = userService.register(context);
        Assert.isTrue(register.longValue() > 0L);

        UserInfoVO userInfoVO = userService.info(register);
        Assert.notNull(userInfoVO);
    }


    /************************************************private************************************************/

    private final static String USERNAME = "ivem";
    private final static String PASSWORD = "123456789";
    private final static String QUESTION = "question";
    private final static String ANSWER = "answer";

    /**
     * 构建注册用户上下文信息
     *
     * @return
     */
    private UserRegisterDTO createUserRegisterDTO() {
        UserRegisterDTO context = new UserRegisterDTO();
        context.setUserName(USERNAME);
        context.setPassword(PASSWORD);
        context.setQuestion(QUESTION);
        context.setAnswer(ANSWER);
        return context;
    }

    /**
     * 构建用户登录上下文实体
     *
     * @return
     */
    private UserLoginDTO createUserLoginDTO() {
        UserLoginDTO userLoginDTO = new UserLoginDTO();
        userLoginDTO.setUserName(USERNAME);
        userLoginDTO.setPassword(PASSWORD);
        return userLoginDTO;
    }

}
