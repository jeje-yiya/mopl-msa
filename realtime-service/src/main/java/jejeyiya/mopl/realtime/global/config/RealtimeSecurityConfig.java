package jejeyiya.mopl.realtime.global.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import jejeyiya.mopl.realtime.global.exception.ErrorResponse;
import jejeyiya.mopl.realtime.global.security.CurrentUser;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import tools.jackson.databind.ObjectMapper;

@Configuration
class RealtimeSecurityConfig {

    @Bean
    OpenAPI realtimeOpenApi() {
        return new OpenAPI()
                .components(new Components()
                        .addSecuritySchemes("BearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT"))
                        .addSecuritySchemes("CsrfToken", new SecurityScheme().type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER).name("X-XSRF-TOKEN")))
                .addSecurityItem(new SecurityRequirement().addList("BearerAuth").addList("CsrfToken"));
    }

    @Bean
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    SecurityFilterChain realtimeSecurity(HttpSecurity http, JwtDecoder decoder, ObjectMapper json,
            Environment environment) throws Exception {
        AuthenticationEntryPoint unauthorized = (request, response, ex) -> {
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
            writeError(json, response, 401, "Unauthorized", "인증이 필요합니다.");
        };
        // The browser contract requires both bearer authentication and the CSRF cookie/header pair.
        var provider = new JwtAuthenticationProvider(decoder);
        var converter = new JwtAuthenticationConverter();
        converter.setJwtPrincipalConverter(CurrentUser::from);
        provider.setJwtAuthenticationConverter(converter);
        var bearer = new BearerTokenAuthenticationFilter(new ProviderManager(provider));
        bearer.setAuthenticationEntryPoint(unauthorized);
        return http
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(bearer, CsrfFilter.class)
                .csrf(csrf -> csrf.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers("/actuator/health", "/actuator/health/**").permitAll();
                    if (environment.matchesProfiles("dev & !prod")) {
                        auth.requestMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**",
                                "/v3/api-docs", "/v3/api-docs.yaml", "/v3/api-docs/**").permitAll();
                    }
                    auth.anyRequest().authenticated();
                })
                .exceptionHandling(errors -> errors.authenticationEntryPoint(unauthorized)
                        .accessDeniedHandler((request, response, ex) -> {
                            if (SecurityContextHolder.getContext().getAuthentication() == null) {
                                unauthorized.commence(request, response, null);
                            } else if (ex instanceof CsrfException) {
                                writeError(json, response, 400, "InvalidCsrfToken", "CSRF 토큰을 확인해 주세요.");
                            } else {
                                writeError(json, response, 403, "AccessDenied", "접근 권한이 없습니다.");
                            }
                        }))
                .build();
    }

    private static void writeError(ObjectMapper json, HttpServletResponse response, int status,
            String name, String message) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        json.writeValue(response.getOutputStream(), new ErrorResponse(name, message));
    }
}
