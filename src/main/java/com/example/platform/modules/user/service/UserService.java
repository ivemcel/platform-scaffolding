package com.example.platform.modules.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.platform.modules.user.entity.dos.User;
import com.example.platform.modules.user.entity.dto.*;
import com.example.platform.modules.user.entity.vo.UserInfoVO;

import java.util.List;

public interface UserService extends IService<User> {

    void saveBatchList(List<User> list);

    Long register(UserRegisterDTO userRegisterDTO);

    String login(UserLoginDTO userLoginDTO);

    void exit(Long userId);

    UserInfoVO info(Long userId);

    String checkUserName(CheckUserNameDTO checkUserNameDTO);

    String checkAnswer(CheckAnswerDTO checkAnswerDTO);

    void resetPassword(ResetPasswordDTO resetPasswordDTO);

    void changePassword(ChangePasswordDTO changePasswordDTO);
}
