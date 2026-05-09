package com.freshman.checkin.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 配置。注册分页插件和乐观锁插件。
 */
@Configuration
// KEYWORD: MyBatis-Plus配置 分页插件PaginationInnerInterceptor 乐观锁插件OptimisticLockerInnerInterceptor
public class MybatisPlusConfig {

    /**
     * KEYWORD: 分页插件(MySQL) PaginationInnerInterceptor 乐观锁插件 OptimisticLockerInnerInterceptor @Version
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // 添加分页插件（MySQL 方言）
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        // 添加乐观锁插件
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
        return interceptor;
    }
}
