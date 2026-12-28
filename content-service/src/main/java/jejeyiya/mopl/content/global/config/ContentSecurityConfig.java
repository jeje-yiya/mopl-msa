package jejeyiya.mopl.content.global.config;

import jakarta.servlet.http.HttpServletResponse;
import jejeyiya.mopl.content.global.exception.ErrorResponse;
import jejeyiya.mopl.content.integration.user.dto.UserSummary;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
class ContentSecurityConfig {

    private static final String[] PUBLIC_RESOURCES = {"/", "/index.html", "/favicon.svg", "/assets/**"};

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, ObjectProvider<JwtDecoder> decoders, ObjectMapper json) throws Exception {
        AuthenticationEntryPoint unauthorized = (request, response, exception) -> {
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
            writeError(json, response, HttpStatus.UNAUTHORIZED, "Unauthorized", "인증이 필요합니다.");
        };

        // 인증 전 요청은 401로 구분하고, 유효한 Bearer 요청에도 CSRF 검증을 적용한다.
        JwtDecoder decoder = decoders.getIfAvailable();
        if (decoder != null) {
            JwtAuthenticationProvider provider = new JwtAuthenticationProvider(decoder);

            JwtAuthenticationConverter defaults = new JwtAuthenticationConverter();
            provider.setJwtAuthenticationConverter(jwt ->
                    new JwtAuthenticationToken(jwt, userSummary(jwt), defaults.convert(jwt).getAuthorities()));
            BearerTokenAuthenticationFilter bearer = new BearerTokenAuthenticationFilter(new ProviderManager(provider));
            bearer.setAuthenticationEntryPoint(unauthorized);
            http.addFilterBefore(bearer, CsrfFilter.class);
        }

        return http
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, PUBLIC_RESOURCES).permitAll()
                        .requestMatchers(HttpMethod.HEAD, PUBLIC_RESOURCES).permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**").permitAll()
                        .anyRequest().authenticated())
                .csrf(csrf -> csrf.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
                .exceptionHandling(errors -> errors.authenticationEntryPoint(unauthorized)
                        .accessDeniedHandler((request, response, e) -> {
                            if (SecurityContextHolder.getContext().getAuthentication() == null) {
                                unauthorized.commence(request, response, null);
                            } else if (e instanceof CsrfException) {
                                writeError(json, response, HttpStatus.BAD_REQUEST, "InvalidCsrfToken", "CSRF 토큰을 확인해 주세요.");
                            } else {
                                writeError(json, response, HttpStatus.FORBIDDEN, "AccessDenied", "접근 권한이 없습니다.");
                            }
                        }))
                .build();
    }

    private static UserSummary userSummary(Jwt jwt) {
        if (!(jwt.getClaims().get("sub") instanceof String subject)) {
            throw new InvalidBearerTokenException("사용자 ID가 필요합니다.");
        }
        UUID id;
        try {
            id = UUID.fromString(subject);
        } catch (IllegalArgumentException e) {
            throw new InvalidBearerTokenException("사용자 ID가 올바르지 않습니다.", e);
        }
        if (!id.toString().equalsIgnoreCase(subject)) {
            throw new InvalidBearerTokenException("사용자 ID가 올바르지 않습니다.");
        }
        String name = jwt.getClaims().get("name") instanceof String value ? value : null;
        String image = jwt.getClaims().get("profileImageUrl") instanceof String value ? value : null;
        return new UserSummary(id, name, image);
    }

    private static void writeError(ObjectMapper json, HttpServletResponse response, HttpStatus status, String name, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        json.writeValue(response.getOutputStream(), new ErrorResponse(name, message, Map.of()));
    }
}
