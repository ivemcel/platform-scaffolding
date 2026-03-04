package com.example.platform.core.config;


import com.example.platform.core.interceptor.TokenInterceptor;
import com.example.platform.core.interceptor.SessionInterceptor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 拦截器配置类
 * @author ffcs
 *
 */
@Slf4j
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    WebMvcConfig(){
        log.info("------------------InterceptorConfig------------------");
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        log.info("---------------------开始加载拦截器---------------------");
//        registry.addInterceptor(tokenInterceptor())
//                .addPathPatterns("/**")  // 拦截所有请求
//                .excludePathPatterns("/login");  // 放行/login接口

        registry.addInterceptor(sessionInterceptor())
                .addPathPatterns("/**");    // 拦截所有请求
//                .excludePathPatterns("/login")  // 排除不需要拦截的路径
//                .excludePathPatterns("/checkCode")
//                .excludePathPatterns("/sendEmailCode");


    }

    //指定允许跨越访问的范围
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // 添加映射路径
        registry.addMapping("/**")
                // 放行哪些原始域
                .allowedOriginPatterns("*")
                // 是否发送Cookie信息
                .allowCredentials(true)
                // 放行哪些原始域(请求方式)
                .allowedMethods("GET", "HEAD", "POST", "PUT", "DELETE", "OPTIONS", "PATCH")
                // 放行哪些原始域(头部信息)
                .allowedHeaders("*")
                // 暴露哪些头部信息（因为跨域访问默认不能获取全部头部信息）
                .exposedHeaders("*")
                // 预请求的结果有效期，默认1800分钟,3600是一小时
                .maxAge(3600);
    }

    @Bean
    public TokenInterceptor tokenInterceptor() {
        return new TokenInterceptor();
    }

    @Bean
    public SessionInterceptor sessionInterceptor() {
        return new SessionInterceptor();
    }

}
