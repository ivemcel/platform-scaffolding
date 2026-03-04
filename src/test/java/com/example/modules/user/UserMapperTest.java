package com.example.modules.user;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.platform.PlatformApplication;
import com.example.platform.modules.user.entity.dos.User;
import com.example.platform.modules.user.mapper.UserMapper;
import com.example.platform.modules.user.service.UserService;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author jsq
 *
 * 注释掉WebSocketConfig类才可以测试！！？
 *
 */
//@RunWith(SpringRunner.class)        //Junit4
@RunWith(SpringJUnit4ClassRunner.class)
@SpringBootTest(classes = PlatformApplication.class)
public class UserMapperTest {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private UserService userService;

//    private static UserMapper userMapper;

//    @BeforeClass
//    public static void setUpMybatisDatabase() {
//        SqlSessionFactory builder = new MybatisSqlSessionFactoryBuilder().build(UserMapperTest.class.getClassLoader().getResourceAsStream("mybatisTestConfiguration/UserMapperTestConfiguration.xml"));
//        final MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
//        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
//        interceptor.addInnerInterceptor(new PaginationInnerInterceptor());
//        builder.getConfiguration().addInterceptor(interceptor);
//        //you can use builder.openSession(false) to not commit to database
//        userMapper = builder.getConfiguration().getMapper(UserMapper.class, builder.openSession(true));
//
//    }

    @Test
    public void TestInsertBatchSomeColumn2() {
        long start = System.currentTimeMillis();
        List<User> userList = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            User user = new User();
            user.setUserName("test1" + i);
            user.setPassword("123456");
            user.setCreateUser("admin");
            user.setCreateUser("admin");
            userList.add(user);
        }

        int batchSize = 300;
        int totalSize = userList.size();
        int insertTimes = (totalSize + batchSize - 1) / batchSize; // 计算插入次数
        System.out.println("======================================================");
        System.out.println("insertTimes:" + insertTimes + ",totalSize:" + totalSize);

        for (int i = 0; i < insertTimes; i++) {
            int fromIndex = i * batchSize;
            int toIndex = Math.min((i + 1) * batchSize, totalSize);
            List<User> sublist = userList.subList(fromIndex, toIndex);
            userService.saveBatch(sublist);
        }
        long end = System.currentTimeMillis();
        System.out.println(String.format("总耗时：%s ms",  end - start));

    }


    @Test
    public void testHotlineReportLinkage(){
        List<String> provinceCodeList = Arrays.asList("8110000", "8120000", "8130000");

        List<String> provinceBusinessTypeList = provinceCodeList.stream()
                .map(province -> "hotlineReportLinkage" + province)
                .collect(Collectors.toList());

        System.out.println(provinceBusinessTypeList);
    }

    public static List<User> filterByTime(List<User> list, Date startDate, Date endDate) {
        return list.stream()
                .filter(report -> report.getCreateTime().after(startDate) && report.getCreateTime().before(endDate))
                .collect(Collectors.toList());
    }


    @Test
    public void TestInsertBatchSomeColumn() {
//        List<User> userList = userMapper.selectAll();
//        userList.forEach(System.out::println);
        long start = System.currentTimeMillis();
        List<User> userList = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            User user = new User();
            user.setUserName("test1" + i);
            user.setPassword("123456");
            user.setCreateUser("admin");
            user.setCreateUser("admin");
            userList.add(user);
        }

        // 分片插入（每 1000 条执行一次批量插入）
        int batchSize = 1000;
        int totalSize = userList.size();
        // 需要执行的次数
        int insertTimes = totalSize / batchSize;
        // 最后一次执行需要提交的记录数（防止可能不足 1000 条）
        int lastSize = batchSize;
        if (totalSize % batchSize != 0) {
            insertTimes++;
            lastSize = totalSize % batchSize;
        }
        System.out.println("insertTimes:" + insertTimes + ",lastSize:" + lastSize);
        for (int i = 0; i < insertTimes; i++) {
            if (insertTimes == i + 1) {
                batchSize = lastSize;
            }
            // 分片执行批量插入
            //userMapper.insertBatchSomeColumn(userList.subList(i * batchSize, (i * batchSize + batchSize)));
        }
        long end = System.currentTimeMillis();
        //10000条总耗时：710 ms
        //10000条
        // rewriteBatchedStatements默认false总耗时 998ms
        // #使用rewriteBatchedStatements=true总耗时：1083ms
        System.out.println(String.format("总耗时：%s ms",  end - start));
    }


    @Test
    public void insertBatchSomeColumn() {
//        List<User> userList = userMapper.selectAll();
//        userList.forEach(System.out::println);
        long start = System.currentTimeMillis();
        List<User> userList = new ArrayList<>();
        for (int i = 0; i < 10000; i++) {
            User user = new User();
            user.setUserName("test1" + i);
            user.setPassword("123456");
            user.setCreateUser("admin");
            user.setCreateUser("admin");
            userList.add(user);
        }
        // 批量插入
        int isSuccess = userMapper.insertBatchSomeColumn(userList);
        System.out.println("isSuccess:" + isSuccess);
        long end = System.currentTimeMillis();
        System.out.println(String.format("总耗时：%s ms",  end - start));
    }


    @Test
    public void insertBatch(){
        long start = System.currentTimeMillis();
        List<User> userList = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            User user = new User();
            user.setUserName("save" + i);
            user.setPassword("123456");
            user.setCreateUser("admin");
            user.setCreateUser("admin");
            userList.add(user);
        }
        // 批量插入
        boolean isSuccess = userService.saveBatch(userList);
        long end = System.currentTimeMillis();
        //10000条  rewriteBatchedStatements默认false总耗时2141 ms   #使用rewriteBatchedStatements=true总耗时：1329 ms
        System.out.println(String.format("总耗时：%s ms",  end - start));
    }

    @Test
    public void jdbcInsertBatch(){
        long start = System.currentTimeMillis();
        List<User> userList = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            User user = new User();
            user.setUserName("username" + i);
            user.setPassword("123456");
            user.setCreateUser("admin");
            user.setCreateUser("admin");
            userList.add(user);
        }
        // 批量插入
        userService.saveBatchList(userList);
        long end = System.currentTimeMillis();
        //10000条 总耗时：302 ms
        System.out.println(String.format("总耗时：%s ms",  end - start));
    }

    @Test
    public void page(){
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("create_user", "admin");
        // 查询第 2 页数据，每页 10 条
        Page<User> page = new Page<>(1, 100);
        page = userMapper.selectPage(page, queryWrapper);
        System.out.println("总记录数：" + page.getTotal());
        System.out.println("总共多少页：" + page.getPages());
        System.out.println("当前页码：" + page.getCurrent());
        // 当前页数据
        List<User> users = page.getRecords();
        users.forEach(System.out::println);
    }
}
