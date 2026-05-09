package com.freshman.checkin.config;

import com.freshman.checkin.interceptor.JwtInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web 配置。配置 CORS（允许跨域）和注册 JWT 拦截器。
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final JwtInterceptor jwtInterceptor;

    public WebConfig(JwtInterceptor jwtInterceptor) {
        this.jwtInterceptor = jwtInterceptor;
    }

    /**
     * 配置 CORS 跨域访问规则，允许所有来源和方法。
     */
    // KEYWORD: CORS跨域配置 addCorsMappings 允许所有来源
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")                      // 匹配所有路径
                .allowedOriginPatterns("*")              // 允许所有来源域名
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")                     // 允许所有请求头
                .exposedHeaders("Content-Disposition", "Content-Type") // 暴露给前端的响应头
                .allowCredentials(true)                  // 允许携带凭证（cookie 等）
                .maxAge(3600);                           // 预检请求缓存 1 小时
    }

    /**
     * 注册 JWT 拦截器。拦截 /api/** 路径，排除 /api/auth/**（登录注册）
     * 和 /api/test/**（测试接口）。
     */
    // KEYWORD: 拦截器注册 JwtInterceptor注册 排除/api/auth 排除/api/test
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/api/**")                          // 拦截所有 /api/ 开头的请求
                .excludePathPatterns("/api/auth/**", "/api/test/**"); // 排除无需认证的路径
    }
}
