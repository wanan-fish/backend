package com.demo.backend.config;

import com.demo.backend.security.OperationPermissionInterceptor;
import com.demo.backend.security.SessionAuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final SessionAuthInterceptor sessionAuthInterceptor;
    private final OperationPermissionInterceptor operationPermissionInterceptor;

    public WebMvcConfig(
            SessionAuthInterceptor sessionAuthInterceptor,
            OperationPermissionInterceptor operationPermissionInterceptor
    ) {
        this.sessionAuthInterceptor = sessionAuthInterceptor;
        this.operationPermissionInterceptor = operationPermissionInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(sessionAuthInterceptor)
            .addPathPatterns(
                "/api/book/**",
                "/api/reader/**",
                "/api/borrow/**",
                "/api/publisher/**",
                "/api/admin/**",
                "/api/inventory/**",
                "/api/system/**"
            )
                .excludePathPatterns("/api/auth/**", "/api/permission/**");

        registry.addInterceptor(operationPermissionInterceptor)
            .addPathPatterns(
                "/api/book/**",
                "/api/reader/**",
                "/api/borrow/**",
                "/api/publisher/**",
                "/api/admin/**",
                "/api/inventory/**",
                "/api/system/**"
            )
                .excludePathPatterns("/api/auth/**", "/api/permission/**");
    }
}

