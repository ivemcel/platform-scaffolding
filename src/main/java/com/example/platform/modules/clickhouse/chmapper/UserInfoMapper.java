package com.example.platform.modules.clickhouse.chmapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.platform.modules.clickhouse.entity.UserInfo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface UserInfoMapper extends BaseMapper<UserInfo> {

    // 写入数据
    void saveData (UserInfo userInfo) ;
    // ID 查询
    UserInfo selectById (@Param("id") Integer id) ;
    // 查询全部
    List<UserInfo> selectList () ;

}