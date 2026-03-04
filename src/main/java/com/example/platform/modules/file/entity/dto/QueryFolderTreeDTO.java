package com.example.platform.modules.file.entity.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 查询文件夹树的上文实体信息
 */
@Data
public class QueryFolderTreeDTO implements Serializable {

    private static final long serialVersionUID = 2812241666707882447L;

    /**
     * 当前登录的用户ID
     */
    private Long userId;

}
