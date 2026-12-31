package org.example.service;

import org.example.entity.User;
import org.example.enums.Role;
import org.example.repository.*;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class CustomUserDetailsService implements UserDetailsService {
    private final UserRepository users;
    private final HospitalStaffRepository staff;

    public CustomUserDetailsService(UserRepository users, HospitalStaffRepository staff) {
        this.users = users;
        this.staff = staff;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        User user = users.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Kullanıcı bulunamadı"));

        List<String> authorities = new ArrayList<>();
        authorities.add("ROLE_" + user.getRole().name());
        if (user.getRole() == Role.HOSPITAL) {
            authorities.addAll(List.of("VERIFY", "STOCK", "TRANSFER"));
        }
        if (user.getRole() == Role.STAFF) {
            staff.findByUserId(user.getId()).ifPresent(s -> {
                if (s.isCanVerify()) authorities.add("VERIFY");
                if (s.isCanManageStock()) authorities.add("STOCK");
                if (s.isCanTransfer()) authorities.add("TRANSFER");
            });
        }
        return org.springframework.security.core.userdetails.User
                .withUsername(user.getEmail())
                .password(user.getPasswordHash())
                .authorities(authorities.toArray(new String[0]))
                .build();
    }
}