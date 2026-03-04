package com.example.platform.modules.clickhouse.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import java.util.Date;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "user_info")
public class UserInfo {
    @TableField(value = "id")
    private Integer id;

    @TableField(value = "user_name")
    private Object userName;

    @TableField(value = "pass_word")
    private Object passWord;

    @TableField(value = "phone")
    private Object phone;

    @TableField(value = "create_day")
    private Date createDay;
}