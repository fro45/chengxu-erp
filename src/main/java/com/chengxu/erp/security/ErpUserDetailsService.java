package com.chengxu.erp.security;

import com.chengxu.erp.repo.SysUserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class ErpUserDetailsService implements UserDetailsService {

    private final SysUserRepository userRepository;

    public ErpUserDetailsService(SysUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return userRepository.findByUsername(username)
                .map(ErpUserDetails::new)
                .orElseThrow(() -> new UsernameNotFoundException("用户不存在"));
    }
}
