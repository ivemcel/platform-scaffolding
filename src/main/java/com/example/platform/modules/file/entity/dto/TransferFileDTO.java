package com.example.platform.modules.file.entity.dto;

import com.example.platform.modules.file.entity.dos.UserFile;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 文件转移操作上下文实体对象
 */
@Data
public class TransferFileDTO implements Serializable {

    private static final long serialVersionUID = 8275733772636224847L;

    /**
     * 要转移的文件ID集合
     */
    private List<Long> fileIdList;

    /**
     * 目标文件夹ID
     */
    private Long targetParentId;

    /**
     * 当前登录的用户ID
     */
    private Long userId;

    /**
     * 要转移的文件列表
     */
    private List<UserFile> prepareRecords;

}
