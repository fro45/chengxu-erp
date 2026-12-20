package com.chengxu.erp.security;

import com.chengxu.erp.common.ApiException;
import com.chengxu.erp.domain.Role;
import com.chengxu.erp.domain.SysUser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class Auths {

    private Auths() {
    }

    public static SysUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof ErpUserDetails details)) {
            throw ApiException.unauthorized("请先登录");
        }
        return details.getUser();
    }

    public static String currentDisplayName() {
        return currentUser().getDisplayName();
    }

    public static void requireAny(Role... roles) {
        Role current = currentUser().getRole();
        if (current == Role.ADMIN) {
            return;
        }
        for (Role role : roles) {
            if (current == role) {
                return;
            }
        }
        throw ApiException.forbidden("无权执行该操作");
    }
}
