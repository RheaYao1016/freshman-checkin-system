package com.freshman.checkin.util;

import com.freshman.checkin.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 工具类。使用 HS256 算法生成和解析 token，载荷包含 userId/username/role。
 */
@Component
public class JwtUtil {

    private final JwtProperties jwtProperties;

    /** KEYWORD: JWT签名密钥 HS256 */
    private Key key;

    public JwtUtil(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
    }

    /**
     * 初始化方法：根据配置的密钥字符串生成 HMAC-SHA 密钥对象。
     */
    @PostConstruct
    public void init() {
        this.key = Keys.hmacShaKeyFor(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 生成 JWT token。载荷包含 userId/username/role，有效期 24 小时。
     *
     * @param userId   用户 ID
     * @param username 用户名
     * @param role     用户角色
     * @return 签名的 JWT 字符串
     */
    // KEYWORD: JWT生成 generateToken HS256 含userId/username/role 有效期24h
    public String generateToken(Long userId, String username, String role) {
        Date now = new Date();
        // 计算过期时间（秒级配置值转为毫秒）
        Date expireAt = new Date(now.getTime() + jwtProperties.getExpireSeconds() * 1000);
        // 构建自定义 claims 载荷
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("username", username);
        claims.put("role", role);
        return Jwts.builder()
                .setClaims(claims)               // 设置自定义载荷
                .setSubject(username)             // 设置主题为用户名
                .setIssuedAt(now)                 // 设置签发时间
                .setExpiration(expireAt)          // 设置过期时间
                .signWith(key, SignatureAlgorithm.HS256) // 使用 HS256 算法签名
                .compact();
    }

    /**
     * 解析 token 获取 Claims 载荷。
     *
     * @param token JWT 字符串
     * @return Claims 对象
     */
    // KEYWORD: JWT解析 parseToken 提取Claims载荷
    public Claims parseToken(String token) {
        return parseClaims(token).getBody();
    }

    /**
     * 从 token 中提取用户 ID。
     *
     * @param token JWT 字符串
     * @return 用户 ID
     */
    public Long getUserId(String token) {
        Claims claims = parseToken(token);
        Object value = claims.get("userId");
        return value == null ? null : Long.valueOf(String.valueOf(value));
    }

    /**
     * 从 token 中提取用户名。
     *
     * @param token JWT 字符串
     * @return 用户名
     */
    public String getUsername(String token) {
        return parseToken(token).get("username", String.class);
    }

    /**
     * 从 token 中提取角色。
     *
     * @param token JWT 字符串
     * @return 角色（STUDENT / COUNSELOR / ADMIN）
     */
    public String getRole(String token) {
        return parseToken(token).get("role", String.class);
    }

    /**
     * 校验 token 是否有效（未过期且签名正确）。
     *
     * @param token JWT 字符串
     * @return true 有效，false 无效
     */
    // KEYWORD: JWT校验 validateToken 验证签名和过期
    public boolean validateToken(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException exception) {
            // token 过期、签名不匹配或格式错误均视为无效
            return false;
        }
    }

    /**
     * 解析并验证 JWT 签名，返回 Jws 对象。
     *
     * @param token JWT 字符串
     * @return 解析后的 Jws 对象
     */
    // KEYWORD: parseClaims 解析JWS 设置签名密钥
    private Jws<Claims> parseClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(key)   // 设置签名密钥
                .build()
                .parseClaimsJws(token);
    }
}
