package com.freshman.checkin.interceptor;

import com.freshman.checkin.common.ResultCode;
import com.freshman.checkin.constant.RoleConstants;
import com.freshman.checkin.exception.BusinessException;
import com.freshman.checkin.util.JwtUtil;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * JWT 拦截器。验证请求头中的 Bearer token，解析用户身份和角色，按 URI 路径前缀做角色权限校验。
 */
@Component
public class JwtInterceptor implements HandlerInterceptor {

    /** 存储在 request attribute 中的用户 ID 键名 */
    public static final String ATTR_USER_ID = "currentUserId";
    /** 存储在 request attribute 中的用户名键名 */
    public static final String ATTR_USERNAME = "currentUsername";
    /** 存储在 request attribute 中的角色键名 */
    public static final String ATTR_ROLE = "currentUserRole";

    private final JwtUtil jwtUtil;

    public JwtInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    /**
     * 请求预处理：从 Authorization 头提取 Bearer token，解析 userId/username/role，
     * 按 URI 前缀校验角色权限，将用户信息存入 request attribute。
     *
     * @param request  当前 HTTP 请求
     * @param response 当前 HTTP 响应
     * @param handler  请求的目标处理器
     * @return true 放行，false 拦截
     */
    // KEYWORD: preHandle JWT校验拦截 Authorization Bearer token解析 角色校验
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 从请求头中获取 Authorization 字段
        String authHeader = request.getHeader("Authorization");
        // 检查 Authorization 头是否存在且以 "Bearer " 开头
        if (!StringUtils.hasText(authHeader) || !authHeader.startsWith("Bearer ")) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "Missing or invalid Authorization header");
        }
        // 截取 "Bearer " 之后的 token 字符串
        String token = authHeader.substring(7);
        // 校验 token 是否有效
        if (!jwtUtil.validateToken(token)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "Invalid or expired token");
        }
        // 从 token 中提取角色信息
        String role = jwtUtil.getRole(token);
        // 根据请求 URI 前缀校验角色是否具备访问权限
        validateRole(request.getRequestURI(), role);
        // 将用户 ID、用户名、角色存入 request attribute，供后续处理器使用
        request.setAttribute(ATTR_USER_ID, jwtUtil.getUserId(token));
        request.setAttribute(ATTR_USERNAME, jwtUtil.getUsername(token));
        request.setAttribute(ATTR_ROLE, role);
        return true;
    }

    /**
     * 按 URI 路径前缀做角色权限校验。
     * /api/student/** -> 需 STUDENT 角色
     * /api/counselor/** -> 需 COUNSELOR 角色
     * /api/admin/** -> 需 ADMIN 角色
     *
     * @param requestUri 当前请求的 URI
     * @param role       当前用户的角色
     */
    // KEYWORD: validateRole 角色权限校验 URI前缀鉴权 STUDENT/COUNSELOR/ADMIN
    private void validateRole(String requestUri, String role) {
        // 校验学生接口：仅 STUDENT 角色可访问
        if (requestUri.startsWith("/api/student/") && !RoleConstants.STUDENT.equals(role)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "No permission to access student resources");
        }
        // 校验辅导员接口：仅 COUNSELOR 角色可访问
        if (requestUri.startsWith("/api/counselor/") && !RoleConstants.COUNSELOR.equals(role)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "No permission to access counselor resources");
        }
        // 校验管理员接口：仅 ADMIN 角色可访问
        if (requestUri.startsWith("/api/admin/") && !RoleConstants.ADMIN.equals(role)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "No permission to access admin resources");
        }
    }
}
