package com.example.platform.core.interceptor;

import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 校验Session的拦截器
 *
 */
public class SessionInterceptor implements HandlerInterceptor {
//    @Override
//    public boolean preHandle(HttpServletRequest request, @NotNull HttpServletResponse response, @NotNull Object handler) throws Exception {
//        //session保存的key
//        String SESSION_KEY = "session_key";
//
//        HttpSession session = request.getSession();
//        if (session.getAttribute(SESSION_KEY) != null) {
//            return true;
//        }
//        //String url = "/login?redirect=true";
//        //response.sendRedirect(request.getContextPath() + url);
//
//        // 跳转到vue前端登录页  http://127.0.0.1:2048/login
//        response.sendRedirect("http://127.0.0.1:2048/login");
//        return false;
//    }
}
