package org.example.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable()) // arayüzü bağlarken tekrar ele alacağız
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/users/register", "/error").permitAll()
                        .requestMatchers("/api/donors/**").hasRole("DONOR")
                        .requestMatchers("/api/donations/**").hasRole("DONOR")
                        .requestMatchers("/api/hospital/**").hasRole("HOSPITAL")
                        .requestMatchers("/api/emergencies/**").hasRole("DONOR")
                        .requestMatchers("/api/brotherhood/**").hasRole("DONOR")
                        .requestMatchers("/api/campaigns/*/participation").hasRole("DONOR")
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}