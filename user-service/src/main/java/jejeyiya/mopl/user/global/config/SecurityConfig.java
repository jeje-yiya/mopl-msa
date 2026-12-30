package jejeyiya.mopl.user.global.config;

import jejeyiya.mopl.user.domain.auth.security.LoginFailureHandler;
import jejeyiya.mopl.user.domain.auth.security.LoginQueryValidationFilter;
import jejeyiya.mopl.user.domain.auth.security.LoginSuccessHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@EnableWebSecurity
@Slf4j
public class SecurityConfig {

    private static final String SIGN_IN_PATH = "/api/auth/sign-in";

    /**
     * 사용자 존재 확인 요청에 세션 없이 Bearer JWT 인증을 적용합니다.
     */
    @Bean
    @Order(1)
    SecurityFilterChain userExistenceSecurity(HttpSecurity http, ObjectProvider<JwtDecoder> jwtDecoders,
            @Value("${mopl.security.require-jwt-decoder:false}") boolean requireJwtDecoder) throws Exception {
        JwtDecoder jwtDecoder = jwtDecoders.getIfAvailable();
        if (jwtDecoder == null) {
            String message = "사용자 존재 여부를 조회하려면 JWT 검증기가 필요합니다. "
                    + "spring.security.oauth2.resourceserver.jwt.issuer-uri 속성을 설정하거나 JwtDecoder 빈을 등록하세요.";
            if (requireJwtDecoder) {
                throw new IllegalStateException(message);
            }
            log.warn(message);
        }

        BearerTokenAuthenticationEntryPoint entryPoint = new BearerTokenAuthenticationEntryPoint();
        http.securityMatcher(PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.HEAD, "/api/users/{userId}"))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(entryPoint));

        if (jwtDecoder != null) {
            http.oauth2ResourceServer(server -> server.authenticationEntryPoint(entryPoint)
                    .jwt(jwt -> jwt.decoder(jwtDecoder)));
        }
        return http.build();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            LoginSuccessHandler loginSuccessHandler,
            LoginFailureHandler loginFailureHandler,
            JwtAuthenticationConverter jwtAuthenticationConverter,
            JsonMapper jsonMapper
    ) throws Exception {
        PathPatternRequestMatcher.Builder paths = PathPatternRequestMatcher.withDefaults();
        RequestMatcher signupRequest = paths.matcher(HttpMethod.POST, "/api/users");
        RequestMatcher signInRequest = paths.matcher(HttpMethod.POST, SIGN_IN_PATH);

        return http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/api/auth/csrf-token")
                        .permitAll()
                        .requestMatchers(signupRequest).permitAll()
                        .anyRequest().authenticated())
                .csrf(csrf -> csrf.spa()
                        .ignoringRequestMatchers(signupRequest))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(form -> form
                        .loginProcessingUrl(SIGN_IN_PATH)
                        .successHandler(loginSuccessHandler)
                        .failureHandler(loginFailureHandler)
                        .permitAll())
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(new BearerTokenAuthenticationEntryPoint()))
                .addFilterBefore(
                        new LoginQueryValidationFilter(signInRequest, jsonMapper),
                        UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
