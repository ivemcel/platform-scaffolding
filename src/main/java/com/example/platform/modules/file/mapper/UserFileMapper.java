package com.example.platform.modules.file.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.platform.modules.file.entity.dos.UserFile;
import com.example.platform.modules.file.entity.dto.FileSearchDTO;
import com.example.platform.modules.file.entity.dto.QueryFileListDTO;
import com.example.platform.modules.file.entity.vo.FileSearchResultVO;
import com.example.platform.modules.file.entity.vo.UserFileVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface UserFileMapper extends BaseMapper<UserFile> {
    /**
     * 查询用户的文件列表
     *
     * @param queryFileListDTO
     * @return
     */
    List<UserFileVO> selectFileList(@Param("param") QueryFileListDTO queryFileListDTO);

    List<FileSearchResultVO> searchFile(@Param("param") FileSearchDTO context);

}