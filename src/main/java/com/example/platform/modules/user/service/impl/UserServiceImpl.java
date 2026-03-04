package com.example.platform.modules.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.platform.core.constants.CacheConstant;
import com.example.platform.core.enums.ResponseCodeEnum;
import com.example.platform.core.exception.GlobalException;
import com.example.platform.core.service.MailService;
import com.example.platform.core.utils.IdUtil;
import com.example.platform.core.utils.JwtUtil;
import com.example.platform.core.utils.MessageDigestUtil;
import com.example.platform.core.utils.UUIDUtil;
import com.example.platform.modules.file.constants.FileConstant;
import com.example.platform.modules.file.entity.dos.UserFile;
import com.example.platform.modules.file.entity.dto.CreateFolderDTO;
import com.example.platform.modules.file.service.UserFileService;
import com.example.platform.modules.user.constants.UserConstant;
import com.example.platform.modules.user.converter.UserConverter;
import com.example.platform.modules.user.entity.dto.*;
import com.example.platform.modules.user.entity.vo.UserInfoVO;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.ibatis.session.ExecutorType;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import com.example.platform.modules.user.entity.dos.User;
import com.example.platform.modules.user.mapper.UserMapper;
import com.example.platform.modules.user.service.UserService;

import java.util.Date;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService{

    @Autowired
    private UserConverter userConverter;

    @Autowired
    private UserFileService userFileService;

    @Autowired
    private CacheManager cacheManager;



    /**
     * 用户注册的业务实现
     * 需要实现的功能点：
     * 1、注册用户信息
     * 2、创建新用户的根本目录信息
     * <p>
     * 需要实现的技术难点：
     * 1、该业务是幂等的
     * 2、要保证用户名全局唯一
     * <p>
     * 实现技术难点的处理方案：
     * 1、幂等性通过数据库表对于用户名字段添加唯一索引，我们上有业务捕获对应的冲突异常，转化返回
     *
     * @param userRegisterDTO
     * @return
     */
    @Override
    public Long register(UserRegisterDTO userRegisterDTO) {
        assembleUserEntity(userRegisterDTO);
        doRegister(userRegisterDTO);
        createUserRootFolder(userRegisterDTO);
        return userRegisterDTO.getEntity().getId();
    }

    /**
     * 用户登录业务实现
     * <p>
     * 需要实现的功能：
     * 1、用户的登录信息校验
     * 2、生成一个具有时效性的accessToken
     * 3、将accessToken缓存起来，去实现单机登录
     *
     * @param userLoginDTO
     * @return
     */
    @Override
    public String login(UserLoginDTO userLoginDTO) {
        checkLoginInfo(userLoginDTO);
        generateAndSaveAccessToken(userLoginDTO);
        return userLoginDTO.getAccessToken();
    }

    /**
     * 用户退出登录
     * <p>
     * 1、清除用户的登录凭证缓存
     *
     * @param userId
     */
    @Override
    public void exit(Long userId) {
        try {
            Cache cache = cacheManager.getCache(CacheConstant.DIGITAL_DRIVE_CACHE_NAME);
            cache.evict(UserConstant.USER_LOGIN_PREFIX + userId);
        } catch (Exception e) {
            e.printStackTrace();
            throw new GlobalException("用户退出登录失败");
        }
    }

    /**
     * 查询在线用户的基本信息
     * 1、查询用户的基本信息实体
     * 2、查询用户的根文件夹信息
     * 3、拼装VO对象返回
     *
     * @param userId
     * @return
     */
    @Override
    public UserInfoVO info(Long userId) {
        User entity = getById(userId);
        if (Objects.isNull(entity)) {
            throw new GlobalException("用户信息查询失败");
        }

        UserFile userFile = getUserRootFileInfo(userId);
        if (Objects.isNull(userFile)) {
            throw new GlobalException("查询用户根文件夹信息失败");
        }

        return userConverter.assembleUserInfoVO(entity, userFile);
    }

    /**
     * 用户忘记密码-校验用户名称
     *
     * @param checkUsernameDTO
     * @return
     */
    @Override
    public String checkUserName(CheckUserNameDTO checkUsernameDTO) {
        String question = baseMapper.selectQuestionByUserName(checkUsernameDTO.getUserName());
        if (StringUtils.isBlank(question)) {
            throw new GlobalException("没有此用户");
        }
        return question;
    }

    @Override
    public String checkAnswer(CheckAnswerDTO checkAnswerDTO) {
        QueryWrapper queryWrapper = new QueryWrapper();
        queryWrapper.eq("user_name", checkAnswerDTO.getUserName());
        queryWrapper.eq("question", checkAnswerDTO.getQuestion());
        queryWrapper.eq("answer", checkAnswerDTO.getAnswer());
        int count = (int) count(queryWrapper);

        if (count == 0) {
            throw new GlobalException("密保答案错误");
        }

        return generateCheckAnswerToken(checkAnswerDTO);
    }

    /**
     * 重置用户密码
     * 1、校验token是不是有效
     * 2、重置密码
     *
     * @param resetPasswordDTO
     */
    @Override
    public void resetPassword(ResetPasswordDTO resetPasswordDTO) {
        checkForgetPasswordToken(resetPasswordDTO);
        checkAndResetUserPassword(resetPasswordDTO);
    }

    /**
     * 在线修改密码
     * 1、校验旧密码
     * 2、重置新密码
     * 3、退出当前的登录状态
     *
     * @param changePasswordDTO
     */
    @Override
    public void changePassword(ChangePasswordDTO changePasswordDTO) {
        checkOldPassword(changePasswordDTO);
        doChangePassword(changePasswordDTO);
        exitLoginStatus(changePasswordDTO);
    }


    /************************************************private************************************************/

    /**
     * 实体转化
     * 由上下文信息转化成用户实体，封装进上下文
     *
     * @param userRegisterDTO
     */
    private void assembleUserEntity(UserRegisterDTO userRegisterDTO) {
        User entity = userConverter.userRegisterDTO2User(userRegisterDTO);
        String salt = MessageDigestUtil.md5(UUIDUtil.getUUID());
        String dbPassword = MessageDigestUtil.sha256(MessageDigestUtil.sha1(userRegisterDTO.getPassword()) + salt);
        entity.setId(IdUtil.get());
        entity.setSalt(salt);
        entity.setPassword(dbPassword);
        entity.setCreateTime(new Date());
        entity.setUpdateTime(new Date());
        userRegisterDTO.setEntity(entity);
    }

    /**
     * 实现注册用户的业务
     * 需要捕获数据库的唯一索引冲突异常，来实现全局用户名称唯一
     *
     * @param userRegisterDTO
     */
    private void doRegister(UserRegisterDTO userRegisterDTO) {
        User entity = userRegisterDTO.getEntity();
        if (Objects.nonNull(entity)) {
            try {
                if (!save(entity)) {
                    throw new GlobalException("用户注册失败");
                }
            } catch (DuplicateKeyException duplicateKeyException) {
                throw new GlobalException("用户名已存在");
            }
            return;
        }
        throw new GlobalException(ResponseCodeEnum.ERROR);
    }

    /**
     * 创建用户的根目录信息
     *
     * @param userRegisterDTO
     */
    private void createUserRootFolder(UserRegisterDTO userRegisterDTO) {
        CreateFolderDTO createFolderContext = new CreateFolderDTO();
        createFolderContext.setParentId(FileConstant.TOP_PARENT_ID);
        createFolderContext.setUserId(userRegisterDTO.getEntity().getId());
        createFolderContext.setFolderName(FileConstant.ALL_FILE_CN_STR);
        userFileService.createFolder(createFolderContext);
    }

    /**
     * 校验用户名密码
     *
     * @param userLoginDTO
     */
    private void checkLoginInfo(UserLoginDTO userLoginDTO) {
        String username = userLoginDTO.getUserName();
        String password = userLoginDTO.getPassword();

        User entity = getUserByUserName(username);
        if (Objects.isNull(entity)) {
            throw new GlobalException("用户名称不存在");
        }

        String salt = entity.getSalt();
        String encPassword = MessageDigestUtil.sha256(MessageDigestUtil.sha1(password) + salt);
        String dbPassword = entity.getPassword();
        if (!Objects.equals(encPassword, dbPassword)) {
            throw new GlobalException("密码信息不正确");
        }

        userLoginDTO.setEntity(entity);
    }

    /**
     * 通过用户名称获取用户实体信息
     *
     * @param username
     * @return
     */
    private User getUserByUserName(String username) {
        QueryWrapper queryWrapper = new QueryWrapper();
        queryWrapper.eq("user_name", username);
        return getOne(queryWrapper);
    }

    /**
     * 生成并保存登陆之后的凭证
     *
     * @param userLoginDTO
     */
    private void generateAndSaveAccessToken(UserLoginDTO userLoginDTO) {
        User entity = userLoginDTO.getEntity();

        String accessToken = JwtUtil.generateToken(entity.getUserName(), UserConstant.LOGIN_USER_ID, entity.getId(), UserConstant.ONE_DAY_LONG);

        Cache cache = cacheManager.getCache(CacheConstant.DIGITAL_DRIVE_CACHE_NAME);
        cache.put(UserConstant.USER_LOGIN_PREFIX + entity.getId(), accessToken);

        userLoginDTO.setAccessToken(accessToken);
    }

    /**
     * 获取用户根文件夹信息实体
     *
     * @param userId
     * @return
     */
    private UserFile getUserRootFileInfo(Long userId) {
        return userFileService.getUserRootFile(userId);
    }

    /**
     * 生成用户忘记密码-校验密保答案通过的临时token
     * token的失效时间为五分钟之后
     *
     * @param checkAnswerDTO
     * @return
     */
    private String generateCheckAnswerToken(CheckAnswerDTO checkAnswerDTO) {
        String token = JwtUtil.generateToken(checkAnswerDTO.getUserName(), UserConstant.FORGET_USERNAME, checkAnswerDTO.getUserName(), UserConstant.FIVE_MINUTES_LONG);
        return token;
    }

    /**
     * 验证忘记密码的token是否有效
     *
     * @param resetPasswordDTO
     */
    private void checkForgetPasswordToken(ResetPasswordDTO resetPasswordDTO) {
        String token = resetPasswordDTO.getToken();
        Object value = JwtUtil.analyzeToken(token, UserConstant.FORGET_USERNAME);
        if (Objects.isNull(value)) {
            throw new GlobalException(ResponseCodeEnum.TOKEN_EXPIRE);
        }
        String tokenUsername = String.valueOf(value);
        if (!Objects.equals(tokenUsername, resetPasswordDTO.getUserName())) {
            throw new GlobalException("token错误");
        }
    }

    /**
     * 校验用户信息并重置用户密码
     *
     * @param resetPasswordDTO
     */
    private void checkAndResetUserPassword(ResetPasswordDTO resetPasswordDTO) {
        String username = resetPasswordDTO.getUserName();
        String password = resetPasswordDTO.getPassword();
        User entity = getUserByUserName(username);
        if (Objects.isNull(entity)) {
            throw new GlobalException("用户信息不存在");
        }
        String newDbPassword = MessageDigestUtil.sha256(MessageDigestUtil.sha1(password) + entity.getSalt());
        entity.setPassword(newDbPassword);
        entity.setUpdateTime(new Date());

        if (!updateById(entity)) {
            throw new GlobalException("重置用户密码失败");
        }
    }

    /**
     * 校验用户的旧密码
     * 改不周会查询并封装用户的实体信息到上下文对象中
     *
     * @param changePasswordDTO
     */
    private void checkOldPassword(ChangePasswordDTO changePasswordDTO) {
        Long userId = changePasswordDTO.getUserId();
        String oldPassword = changePasswordDTO.getOldPassword();

        User entity = getById(userId);
        if (Objects.isNull(entity)) {
            throw new GlobalException("用户信息不存在");
        }
        changePasswordDTO.setEntity(entity);
        String encOldPassword = MessageDigestUtil.sha256(MessageDigestUtil.sha1(oldPassword) + entity.getSalt());
        String dbOldPassword = entity.getPassword();
        if (!Objects.equals(encOldPassword, dbOldPassword)) {
            throw new GlobalException("旧密码不正确");
        }
    }

    /**
     * 修改新密码
     *
     * @param changePasswordDTO
     */
    private void doChangePassword(ChangePasswordDTO changePasswordDTO) {
        String newPassword = changePasswordDTO.getNewPassword();
        User entity = changePasswordDTO.getEntity();
        String salt = entity.getSalt();
        String encNewPassword = MessageDigestUtil.sha256(MessageDigestUtil.sha1(newPassword) + salt);
        entity.setPassword(encNewPassword);

        if (!updateById(entity)) {
            throw new GlobalException("修改用户密码失败");
        }
    }

    /**
     * 退出用户的登录状态
     *
     * @param changePasswordDTO
     */
    private void exitLoginStatus(ChangePasswordDTO changePasswordDTO) {
        exit(changePasswordDTO.getUserId());
    }
    /*---------------------------------------测试方法-----------------------------------*/
    @Autowired
    private SqlSessionFactory sqlSessionFactory;

    // 推荐使用构造方法注入
    private final MailService mailService;
    @Autowired  //当有参数的构造方法只有一个时，@Autowired注解可以省略。
    public UserServiceImpl(MailService mailService) {
        this.mailService = mailService;
    }

    private final String adminEmail = "ivemcel@qq.com";

    @Override
    public void saveBatchList(List<User> list) {
        // ExecutorType.SIMPLE: 这个执行器类型不做特殊的事情。它为每个语句的执行创建一个新的预处理语句。
        // ExecutorType.REUSE: 这个执行器类型会复用预处理语句。
        // ExecutorType.BATCH: 这个执行器会批量执行所有更新语句,如果 SELECT 在它们中间执行还会标定它们是 必须的,来保证一个简单并易于理解的行为。

        // 关闭session的自动提交
        SqlSession sqlSession = sqlSessionFactory.openSession(ExecutorType.BATCH, false);
        try {
            UserMapper userMapper = sqlSession.getMapper(UserMapper.class);
            list.forEach(user -> userMapper.selectAll());
            // 提交数据
            sqlSession.commit();
            sqlSession.rollback();
        } catch (Exception e) {
            sqlSession.rollback();
        } finally {
            sqlSession.close();
        }
    }


}
