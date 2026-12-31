package com.devcamp.realestate.config;

import com.devcamp.realestate.dto.ErrorResponse;
import com.devcamp.realestate.repository.CustomerRepository;
import com.devcamp.realestate.repository.EmployeeRepository;
import com.devcamp.realestate.security.JwtAuthFilter;
import com.devcamp.realestate.security.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Phân quyền:
 *  - /api/public, /api/auth: ai cũng gọi được
 *  - /api/account: khách hàng đã đăng nhập
 *  - các API quản trị: nhân viên (STAFF) đọc, thêm, sửa; chỉ ADMIN được xoá
 *  - nhân viên và đăng ký thông báo: chỉ ADMIN
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtService jwt, EmployeeRepository employees,
                                           CustomerRepository customers, ObjectMapper mapper) throws Exception {
        return http
                .csrf(c -> c.disable()) // dùng token trong header, không dùng cookie
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/api/public/**", "/api/auth/login", "/api/auth/customer/**").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**", "/uploads/**", "/error").permitAll()
                        .requestMatchers("/api/auth/me", "/api/uploads", "/api/ai/**").authenticated()
                        .requestMatchers("/api/account/**").hasRole("CUSTOMER")
                        .requestMatchers(HttpMethod.GET, "/api/employees/options").hasAnyRole("ADMIN", "STAFF")
                        .requestMatchers("/api/employees/**", "/api/subscriptions/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/realestates/**").hasAnyRole("ADMIN", "STAFF")
                        .requestMatchers(HttpMethod.DELETE, "/api/**").hasRole("ADMIN")
                        .requestMatchers("/api/**").hasAnyRole("ADMIN", "STAFF")
                        .anyRequest().denyAll())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> write(res, mapper, 401, "Vui lòng đăng nhập"))
                        .accessDeniedHandler((req, res, ex) -> write(res, mapper, 403, "Bạn không có quyền thực hiện thao tác này")))
                .addFilterBefore(new JwtAuthFilter(jwt, employees, customers), UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    private static void write(HttpServletResponse res, ObjectMapper mapper, int status, String message) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json;charset=UTF-8");
        mapper.writeValue(res.getWriter(), new ErrorResponse(message, Map.of()));
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Dự án tự kiểm tra đăng nhập trong AuthService; bean này tắt tài khoản mặc định của Spring. */
    @Bean
    public UserDetailsService userDetailsService() {
        return username -> {
            throw new UsernameNotFoundException(username);
        };
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.origins}") List<String> origins) {
        CorsConfiguration c = new CorsConfiguration();
        c.setAllowedOriginPatterns(origins);
        c.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE"));
        c.setAllowedHeaders(List.of("*"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", c);
        return source;
    }
}
