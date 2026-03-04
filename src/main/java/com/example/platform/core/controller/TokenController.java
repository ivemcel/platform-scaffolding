//package com.example.platform.core.controller;
//
//import com.example.platform.modules.user.entity.dos.User;
//import com.example.platform.core.response.DefaultResult;
//import com.example.platform.core.utils.JwtUtil;
//import io.swagger.annotations.Api;
//import io.swagger.annotations.ApiImplicitParam;
//import io.swagger.annotations.ApiImplicitParams;
//import io.swagger.annotations.ApiOperation;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.web.bind.annotation.*;
//
//import javax.servlet.http.HttpServletRequest;
//
//
//@RestController
//@RequestMapping("/token")
//@Api(value = "用户管理", description = "用户管理")
//@Slf4j
//public class TokenController {
//
//    // @ApiImplicitParam使用示例
//    @GetMapping
//    @ApiOperation(value = "条件查询（DONE）", notes = "备注")
//    @ApiImplicitParams({@ApiImplicitParam(name = "username", value = "用户名")})
//    public DefaultResult<Object> getByUserName(String username) {
//        return DefaultResult.success(username);
//    }
//
//
//    // 如果是 POST PUT 这种带 @RequestBody 的可以不用写 @ApiImplicitParam")
//    @PostMapping("/login")
//    public String login(@RequestBody User user){
//        // 先验证用户的账号密码,账号密码验证通过之后，生成Token
//        String token = JwtUtil.createToken(String.valueOf(user.getId()));
//        return token;
//    }
//
//    @PostMapping("/testToken")
//    public String testToken(HttpServletRequest request){
//        String token = request.getHeader("token");
//        JwtUtil.verifyToken(token);
//        return "请求成功";
//    }
//
//
//}
