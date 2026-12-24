package com.devcamp.realestate.security;

import com.devcamp.realestate.repository.CustomerRepository;
import com.devcamp.realestate.repository.EmployeeRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Đọc header "Authorization: Bearer ..." và đặt người dùng vào SecurityContext. */
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwt;
    private final EmployeeRepository employees;
    private final CustomerRepository customers;

    public JwtAuthFilter(JwtService jwt, EmployeeRepository employees, CustomerRepository customers) {
        this.jwt = jwt;
        this.employees = employees;
        this.customers = customers;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith("Bearer ")) {
            jwt.parse(header.substring(7)).flatMap(this::refresh).ifPresent(user ->
                    SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                            user, null, List.of(new SimpleGrantedAuthority("ROLE_" + user.role())))));
        }
        chain.doFilter(request, response);
    }

    /** Đọc lại quyền từ database, nhờ đó khoá tài khoản hay đổi quyền có hiệu lực ngay. */
    private Optional<CurrentUser> refresh(CurrentUser user) {
        if (user.role() == Role.CUSTOMER) {
            return customers.existsById(user.id()) ? Optional.of(user) : Optional.empty();
        }
        return employees.findById(user.id())
                .filter(e -> "Y".equals(e.getActivated()))
                .map(e -> new CurrentUser(e.getId(), Role.ofEmployee(e.getUserLevel())));
    }
}
