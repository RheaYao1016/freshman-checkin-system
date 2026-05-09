package com.freshman.checkin.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.jwt")
// KEYWORD: JWT配置 secret密钥 expireSeconds过期时间(秒) application.yml绑定
public class JwtProperties {

    private String secret;

    private Long expireSeconds;
}
