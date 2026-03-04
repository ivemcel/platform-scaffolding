package com.example.platform.modules.user.converter;


import com.example.platform.modules.file.entity.dos.UserFile;
import com.example.platform.modules.user.entity.dos.User;
import com.example.platform.modules.user.entity.dto.*;
import com.example.platform.modules.user.entity.request.*;
import com.example.platform.modules.user.entity.vo.UserInfoVO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * 用户模块实体转化工具类
 */
@Mapper(componentModel = "spring")
public interface UserConverter {

    /**
     * UserRegisterRequest转化成UserRegisterDTO
     *
     * @param userRegisterRequest
     * @return
     */
    UserRegisterDTO userRegisterRequest2UserRegisterDTO(UserRegisterRequest userRegisterRequest);

    /**
     * UserRegisterDTO转User
     *
     * @param userRegisterDTO
     * @return
     */
    @Mapping(target = "password", ignore = true)
    User userRegisterDTO2User(UserRegisterDTO userRegisterDTO);

    /**
     * UserLoginRequest转UserLoginDTO
     *
     * @param userLoginRequest
     * @return
     */
    UserLoginDTO userLoginRequest2UserLoginDTO(UserLoginRequest userLoginRequest);

    /**
     * 拼装用户基本信息返回实体
     *
     * @param user
     * @param userFile
     * @return
     */
    @Mapping(source = "user.userName", target = "userName")
    @Mapping(source = "userFile.fileId", target = "rootFileId")
    @Mapping(source = "userFile.filename", target = "rootFilename")
    UserInfoVO assembleUserInfoVO(User user, UserFile userFile);

    /**
     * CheckUsernamePO转CheckUsernameContext
     *
     * @param checkUserNameRequest
     * @return
     */
    CheckUserNameDTO checkUserNameRequest2CheckUserNameDTO(CheckUserNameRequest checkUserNameRequest);

    /**
     * checkAnswerRequest转CheckAnswerDTO
     *
     * @param checkAnswerRequest
     * @return
     */
    CheckAnswerDTO checkAnswerRequest2CheckAnswerDTO(CheckAnswerRequest checkAnswerRequest);

    /**
     * resetPasswordRequest转ResetPasswordDTO
     *
     * @param resetPasswordRequest
     * @return
     */
    ResetPasswordDTO resetPasswordRequest2ResetPasswordDTO(ResetPasswordRequest resetPasswordRequest);

    /**
     * changePasswordRequest转changePasswordDTO
     *
     * @param changePasswordRequest
     * @return
     */
    ChangePasswordDTO changePasswordRequest2ChangePasswordDTO(ChangePasswordRequest changePasswordRequest);
}
