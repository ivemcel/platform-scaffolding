package com.example.modules.clickhouse;

import com.example.platform.PlatformApplication;
import com.example.platform.modules.clickhouse.chmapper.UserInfoMapper;
import com.example.platform.modules.clickhouse.entity.UserInfo;
import com.example.platform.modules.clickhouse.service.UserInfoService;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;

import java.util.*;

/**
 * @author jsq
 *
 * 注释掉WebSocketConfig类才可以测试！！？
 *
 */
//@RunWith(SpringRunner.class)        //Junit4
@RunWith(SpringJUnit4ClassRunner.class)
@SpringBootTest(classes = PlatformApplication.class)
public class UserInfoMapperTest {

    @Autowired
    private UserInfoMapper userInfoMapper;

    @Autowired
    private UserInfoService userInfoService;

    @Test
    public void queryTable(){
        List<UserInfo> userInfos = userInfoService.selectList();
        userInfos.forEach(System.out::println);
    }


}
