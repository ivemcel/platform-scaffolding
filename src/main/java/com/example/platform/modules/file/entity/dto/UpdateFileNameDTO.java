package com.example.platform.modules.file.entity.dto;

import com.example.platform.modules.file.entity.dos.UserFile;
import lombok.Data;

import java.io.Serializable;

/**
 * 文件重命名参数上下文对象
 */
@Data
public class UpdateFileNameDTO implements Serializable {

    private static final long serialVersionUID = 6171000069397717175L;

    /**
     * 要更新的文件ID
     */
    private Long fileId;

    /**
     * 新的文件名称
     */
    private String newFileName;

    /**
     * 当前的登录用户ID
     */
    private Long userId;

    /**
     * 要更新的文件记录实体
     */
    private UserFile entity;

}
