package org.example.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
                // Giriş bilgisi çerezde değil, her istekte başlıkta gittiği için CSRF kapalı
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/index.html", "/app.js", "/favicon.ico",
                                "/api/users/register", "/error").permitAll()
                        .requestMatchers("/api/donors/**", "/api/donations/**",
                                "/api/brotherhood/**", "/api/emergencies/**",
                                "/api/campaigns/*/participation").hasRole("DONOR")
                        .requestMatchers("/api/hospital/staff/**",
                                "/api/hospital/campaigns").hasRole("HOSPITAL")
                        .requestMatchers("/api/hospital/donations/**").hasAuthority("VERIFY")
                        .requestMatchers("/api/hospital/transfers/**").hasAuthority("TRANSFER")
                        .requestMatchers(HttpMethod.POST, "/api/hospital/requests/**").hasAuthority("STOCK")
                        .requestMatchers(HttpMethod.PUT, "/api/hospital/requests/**").hasAuthority("STOCK")
                        .requestMatchers(HttpMethod.POST, "/api/hospital/stock/**").hasAuthority("STOCK")
                        .requestMatchers("/api/hospital/**").hasAnyRole("HOSPITAL", "STAFF")
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}