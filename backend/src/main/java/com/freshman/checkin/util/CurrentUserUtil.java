package com.freshman.checkin.util;

import com.freshman.checkin.common.ResultCode;
import com.freshman.checkin.exception.BusinessException;
import com.freshman.checkin.interceptor.JwtInterceptor;

import javax.servlet.http.HttpServletRequest;

/**
 * 当前用户工具类。从当前 HTTP 请求的 attribute 中读取 JwtInterceptor
 * 设置的用户信息（userId/username/role）。
 */
// KEYWORD: 当前用户工具类 ThreadLocal request attribute 从JwtInterceptor取用户信息
public final class CurrentUserUtil {

    /** 工具类私有构造，禁止实例化 */
    private CurrentUserUtil() {
    }

    /**
     * 从当前请求中获取当前登录用户的 ID。
     *
     * @param request 当前 HTTP 请求
     * @return 当前用户 ID
     */
    public static Long getCurrentUserId(HttpServletRequest request) {
        // 从 request attribute 中取出 JwtInterceptor 存入的用户 ID
        Object value = request.getAttribute(JwtInterceptor.ATTR_USER_ID);
        if (value == null) {
            // 未找到用户上下文，说明未登录或 token 未解析
            throw new BusinessException(ResultCode.UNAUTHORIZED, "Missing current user context");
        }
        return Long.valueOf(String.valueOf(value));
    }

    /**
     * 从当前请求中获取当前登录用户的用户名。
     *
     * @param request 当前 HTTP 请求
     * @return 当前用户名
     */
    public static String getCurrentUsername(HttpServletRequest request) {
        // 从 request attribute 中取出 JwtInterceptor 存入的用户名
        Object value = request.getAttribute(JwtInterceptor.ATTR_USERNAME);
        if (value == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "Missing current user context");
        }
        return String.valueOf(value);
    }

    /**
     * 从当前请求中获取当前登录用户的角色。
     *
     * @param request 当前 HTTP 请求
     * @return 当前用户角色（STUDENT / COUNSELOR / ADMIN）
     */
    public static String getCurrentRole(HttpServletRequest request) {
        // 从 request attribute 中取出 JwtInterceptor 存入的角色
        Object value = request.getAttribute(JwtInterceptor.ATTR_ROLE);
        if (value == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "Missing current user context");
        }
        return String.valueOf(value);
    }
}
