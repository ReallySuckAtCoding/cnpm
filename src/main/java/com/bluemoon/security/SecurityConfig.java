package com.bluemoon.security;

import com.bluemoon.dto.PhanHoiLoi;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final ObjectMapper objectMapper;

    @Value("${bluemoon.cors.allowed-origins:http://localhost:8080,http://127.0.0.1:8080,http://localhost:5500,http://127.0.0.1:5500,null}")
    private String nguonChoPhep;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .cors(c -> c.configurationSource(corsConfigurationSource()))
                .csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/dang-nhap", "/api/v1/tai-khoan/dang-ky").permitAll()
                        // Sprint 4: desktop kiểm tra backend + CSDL trước khi mở giao diện; không có dữ liệu nghiệp vụ
                        .requestMatchers(HttpMethod.GET, "/api/v1/he-thong/suc-khoe").permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/**").authenticated()
                        // Trang tĩnh, Swagger: không chứa dữ liệu nghiệp vụ; dữ liệu chỉ lấy qua /api có kiểm tra quyền
                        .anyRequest().permitAll())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> {
                            Object loi = req.getAttribute(JwtAuthenticationFilter.THUOC_TINH_LOI);
                            String ma = loi == null ? "CHUA_DANG_NHAP" : loi.toString();
                            String tb = "CHUA_DANG_NHAP".equals(ma)
                                    ? "Vui lòng đăng nhập để tiếp tục."
                                    : "Phiên đã hết hạn. Vui lòng đăng nhập lại.";
                            ghiLoi(res, HttpServletResponse.SC_UNAUTHORIZED, ma, tb);
                        })
                        .accessDeniedHandler((req, res, ex) -> ghiLoi(res, HttpServletResponse.SC_FORBIDDEN,
                                "KHONG_CO_QUYEN", "Bạn không có quyền thực hiện thao tác này.")))
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    private void ghiLoi(HttpServletResponse res, int ma, String maLoi, String thongBao) throws IOException {
        res.setStatus(ma);
        res.setCharacterEncoding("UTF-8");
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(res.getOutputStream(), PhanHoiLoi.of(maLoi, thongBao));
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration cfg = new CorsConfiguration();
        cfg.setAllowedOrigins(Arrays.stream(nguonChoPhep.split(",")).map(String::trim).toList());
        cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        cfg.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        UrlBasedCorsConfigurationSource src = new UrlBasedCorsConfigurationSource();
        src.registerCorsConfiguration("/api/**", cfg);
        return src;
    }
}
