package com.wzut.iiot.annotation;

import java.lang.annotation.*;

/** 接口级权限注解：由 PermissionAspect 在后端强制校验，绕过前端直接调用同样生效 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequirePermission {
    String value();
}
