package com.demo.backend.security;

import com.demo.backend.common.ForbiddenException;
import com.demo.backend.permission.service.PermissionStateService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class OperationPermissionInterceptor implements HandlerInterceptor {

    private final PermissionStateService permissionStateService;

    public OperationPermissionInterceptor(PermissionStateService permissionStateService) {
        this.permissionStateService = permissionStateService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        RequireOperation operation = AnnotatedElementUtils.findMergedAnnotation(handlerMethod.getMethod(), RequireOperation.class);
        if (operation == null) {
            operation = AnnotatedElementUtils.findMergedAnnotation(handlerMethod.getBeanType(), RequireOperation.class);
        }
        if (operation == null) {
            return true;
        }

        String opCode = operation.value();
        if (!permissionStateService.hasOperationPermission(opCode)) {
            throw new ForbiddenException("当前角色没有操作权限: " + opCode);
        }
        return true;
    }
}
