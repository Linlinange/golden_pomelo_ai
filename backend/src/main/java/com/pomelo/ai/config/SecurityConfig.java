package com.pomelo.ai.config;

import com.pomelo.ai.utils.TokenUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final TokenUtils tokenUtils;

    @Value("${pomelo.admin.user-ids:1}")
    private String adminUserIds;

    public SecurityConfig(TokenUtils tokenUtils) {
        this.tokenUtils = tokenUtils;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // Public read endpoints
                .requestMatchers(HttpMethod.GET, "/api/**").permitAll()
                // Public POST endpoints
                .requestMatchers("/api/auth/register", "/api/auth/login").permitAll()
                .requestMatchers("/api/quiz/submit").permitAll()
                .requestMatchers("/api/qa/ask").permitAll()
                .requestMatchers("/api/recommend/record").permitAll()
                .requestMatchers("/api/upload").permitAll()
                .requestMatchers("/api/farmer/upload").permitAll()
                .requestMatchers("/api/consumer/scene-recommend").permitAll()
                .requestMatchers("/api/traceability/product/**").permitAll()
                .requestMatchers("/api/traceability/code/**").permitAll()
                .requestMatchers("/uploads/**").permitAll()
                .requestMatchers("/api/health").permitAll()
                // Everything else needs auth (admin endpoints use @PreAuthorize)
                .anyRequest().authenticated()
            )
            .addFilterBefore(new TokenAuthFilter(tokenUtils, adminUserIds),
                    UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    static class TokenAuthFilter extends OncePerRequestFilter {

        private final TokenUtils tokenUtils;
        private final Set<Long> adminIds;

        TokenAuthFilter(TokenUtils tokenUtils, String adminUserIds) {
            this.tokenUtils = tokenUtils;
            this.adminIds = Arrays.stream(adminUserIds.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .map(Long::parseLong)
                    .collect(Collectors.toSet());
        }

        @Override
        protected void doFilterInternal(HttpServletRequest request,
                                        HttpServletResponse response,
                                        FilterChain chain)
                throws ServletException, IOException {
            String auth = request.getHeader("Authorization");
            if (auth != null && auth.startsWith("Bearer ")) {
                String token = auth.substring(7);
                Long userId = tokenUtils.getUserId(token);
                if (userId != null) {
                    boolean isAdmin = tokenUtils.isAdmin(token) || adminIds.contains(userId);
                    var authorities = isAdmin
                            ? Collections.singletonList(new SimpleGrantedAuthority("ROLE_ADMIN"))
                            : Collections.<SimpleGrantedAuthority>emptyList();
                    var authentication =
                            new org.springframework.security.authentication
                                    .UsernamePasswordAuthenticationToken(userId, token, authorities);
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            }
            chain.doFilter(request, response);
        }
    }
}