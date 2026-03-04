package com.example.platform.modules.recycle.service;

import com.example.platform.modules.file.entity.vo.UserFileVO;
import com.example.platform.modules.recycle.dto.DeleteDTO;
import com.example.platform.modules.recycle.dto.QueryRecycleFileListDTO;
import com.example.platform.modules.recycle.dto.RestoreDTO;


import java.util.List;

public interface RecycleService {

    /**
     * 查询用户的回收站文件列表
     *
     * @param context
     * @return
     */
    List<UserFileVO> recycles(QueryRecycleFileListDTO context);

    /**
     * 文件还原
     *
     * @param context
     */
    void restore(RestoreDTO context);

    /**
     * 文件彻底删除
     *
     * @param context
     */
    void delete(DeleteDTO context);

}
