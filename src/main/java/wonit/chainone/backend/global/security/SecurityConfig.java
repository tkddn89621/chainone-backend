package wonit.chainone.backend.global.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import tools.jackson.databind.json.JsonMapper;
import wonit.chainone.backend.global.apiPayload.ApiResponse;
import wonit.chainone.backend.global.security.exception.AuthErrorCode;

@Configuration
public class SecurityConfig {
    @Bean
    SecretKey jwtSecretKey(@Value("${auth.jwt.secret}") String secret) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET must contain at least 32 UTF-8 bytes");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey key) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey key) {
        return NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JsonMapper jsonMapper) throws Exception {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("role");
        authorities.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter jwtConverter = new JwtAuthenticationConverter();
        jwtConverter.setJwtGrantedAuthoritiesConverter(authorities);
        // 운영(ADMIN) 전용 화면: 가입 승인, 기업 계정, 처리·조회 기록
        var employeeOperationsEndpoints = new OrRequestMatcher(
                PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.GET, "/api/v1/employees/companies/signups"),
                PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.GET, "/api/v1/employees/companies/{companyId}/signup"),
                PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/api/v1/employees/companies/{companyId}/approve"),
                PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/api/v1/employees/companies/{companyId}/reject"),
                PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.GET, "/api/v1/employees/companies/locks"),
                PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.GET, "/api/v1/employees/logs"));
        // 심사(REVIEWER) 전용 화면: 기업 심사 정보 조회·수정·수정 이력
        var creditInfoEndpoints = new OrRequestMatcher(
                PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.GET, "/api/v1/employees/credit-infos"),
                PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.GET, "/api/v1/employees/credit-infos/logs"),
                PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/api/v1/employees/companies/{companyId}/credit-infos"));
        AuthenticationEntryPoint authenticationEntryPoint = (request, response, error) -> {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            AuthErrorCode authError = AuthErrorCode.TOKEN_INVALID;
            String authorization = request.getHeader("Authorization");
            if (authorization == null || authorization.isBlank()) {
                authError = AuthErrorCode.TOKEN_NOT_EXIST;
            } else {
                for (Throwable cause = error; cause != null; cause = cause.getCause()) {
                    if (cause.getMessage() != null
                            && cause.getMessage().toLowerCase(Locale.ROOT).contains("expired")) {
                        authError = AuthErrorCode.TOKEN_EXPIRED;
                        break;
                    }
                }
            }
            jsonMapper.writeValue(response.getOutputStream(),
                    ApiResponse.onFailure(authError, null));
        };

        http.csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/v1/auth/companies/login", "/api/v1/auth/employees/login",
                                "/api/v1/auth/employees/network",
                                "/api/v1/companies/signup",
                                "/api/v1/companies/signup/**",
                                "/api/v1/companies/check-id",
                                "/api/v1/terms",
                                "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/api/v1/employees/review/dashboard").hasAnyRole("ADMIN", "REVIEWER")
                        .requestMatchers("/api/v1/employees/review/**").hasRole("REVIEWER")
                        .requestMatchers(creditInfoEndpoints).hasRole("REVIEWER")
                        .requestMatchers(employeeOperationsEndpoints).hasRole("ADMIN")
                        .requestMatchers("/api/v1/employees/**").hasAnyRole("ADMIN", "REVIEWER", "LOAN")
                        // 기업 전용 처리(발주 진행, 생산자금). 나머지 기업 API는 컨트롤러에서 accountType으로 확인한다.
                        .requestMatchers(HttpMethod.POST, "/api/v1/companies/orders", "/api/v1/companies/orders/**")
                                .hasRole("COMPANY")
                        .requestMatchers("/api/v1/companies/loans", "/api/v1/companies/limit-applications",
                                "/api/v1/companies/grade").hasRole("COMPANY")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter))
                        .authenticationEntryPoint(authenticationEntryPoint))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler((request, response, error) -> {
                            response.setStatus(HttpStatus.FORBIDDEN.value());
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            jsonMapper.writeValue(response.getOutputStream(),
                                    ApiResponse.onFailure(AuthErrorCode.ACCESS_DENIED, null));
                        }));
        return http.build();
    }

    // 프론트 개발 서버·배포 주소에서 오는 호출을 허용한다. 주소는 CORS_ALLOWED_ORIGINS 환경변수(쉼표 구분)로 바꾼다.
    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${cors.allowed-origins:http://localhost:5173}") String allowedOrigins) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.stream(allowedOrigins.split(","))
                .map(String::trim).filter(origin -> !origin.isEmpty()).toList());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    // 토큰 없음/만료/위조를 구분해 응답 코드를 정한다.
    static AuthErrorCode resolveAuthErrorCode(AuthenticationException error) {
        if (!(error instanceof OAuth2AuthenticationException)) {
            return AuthErrorCode.TOKEN_NOT_EXIST;
        }
        String message = error.getMessage();
        if (message != null && message.contains("expired")) {
            return AuthErrorCode.TOKEN_EXPIRED;
        }
        return AuthErrorCode.TOKEN_INVALID;
    }
}
