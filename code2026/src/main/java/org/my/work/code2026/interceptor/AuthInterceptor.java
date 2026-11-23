package org.my.work.code2026.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.my.work.code2026.common.*;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;

@Component
public class AuthInterceptor implements HandlerInterceptor {
    @Resource
    private JwtUtil jwtUtil;
    @Resource
    private ObjectMapper objectMapper;

    private final AntPathMatcher matcher = new AntPathMatcher();

    private static final String[] WHITE_LIST = {
            "/", "/login", "/register", "/captcha", "/error",
            "/files/**", "/ai/chat", "/favicon.ico"
    };

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;

        String path = request.getRequestURI();
        for (String pattern : WHITE_LIST) {
            if (matcher.match(pattern, path)) return true;
        }

        String auth = request.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            write(response, Result.unauthorized("请先登录"));
            return false;
        }

        LoginUser user = jwtUtil.parse(auth.substring(7));
        if (user == null) {
            write(response, Result.unauthorized("登录已过期，请重新登录"));
            return false;
        }
        UserContext.set(user);

        if (handler instanceof HandlerMethod hm) {
            RequireRole ann = hm.getMethodAnnotation(RequireRole.class);
            if (ann == null) ann = hm.getBeanType().getAnnotation(RequireRole.class);
            if (ann != null && !Arrays.asList(ann.value()).contains(user.getRole())) {
                write(response, Result.forbidden("无权限访问该功能"));
                return false;
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
    }

    private void write(HttpServletResponse response, Result result) throws Exception {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(result));
    }
}
