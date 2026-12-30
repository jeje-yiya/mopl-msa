package jejeyiya.mopl.realtime.global.config;

import static org.springframework.security.config.Customizer.withDefaults;

import jejeyiya.mopl.realtime.domain.follow.controller.FollowController;
import jejeyiya.mopl.realtime.global.exception.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import tools.jackson.databind.json.JsonMapper;

@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@Slf4j
public class SecurityConfig {

    /**
     * 팔로우 등록은 세션을 사용하지 않고 검증된 Bearer JWT로 인증합니다.
     */
    @Bean
    @Order(1)
    SecurityFilterChain followRegistrationSecurity(HttpSecurity http, ObjectProvider<JwtDecoder> jwtDecoders,
            JsonMapper jsonMapper, @Value("${mopl.security.require-jwt-decoder:false}") boolean requireJwtDecoder)
            throws Exception {
        JwtDecoder jwtDecoder = jwtDecoders.getIfAvailable();
        if (jwtDecoder == null) {
            String message = "팔로우 등록에 JWT 검증기가 필요합니다. "
                    + "spring.security.oauth2.resourceserver.jwt.issuer-uri 속성을 설정하거나 JwtDecoder 빈을 등록하세요.";
            if (requireJwtDecoder) {
                throw new IllegalStateException(message);
            }
            log.warn(message);
        }

        AuthenticationEntryPoint entryPoint = bearerEntryPoint(jsonMapper);
        http.securityMatcher(PathPatternRequestMatcher.withDefaults()
                        .matcher(HttpMethod.POST, FollowController.FOLLOWS_PATH))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(entryPoint));

        if (jwtDecoder != null) {
            http.oauth2ResourceServer(server -> server
                    .authenticationEntryPoint(entryPoint)
                    .jwt(jwt -> jwt.decoder(jwtDecoder)));
        }
        return http.build();
    }

    /**
     * JWT 검증기가 구성되면 OpenAPI를 포함한 기본 경로에도 Bearer 인증을 적용합니다.
     */
    @Bean
    SecurityFilterChain defaultSecurity(HttpSecurity http, ObjectProvider<JwtDecoder> jwtDecoders) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                .anyRequest().authenticated());

        JwtDecoder jwtDecoder = jwtDecoders.getIfAvailable();
        if (jwtDecoder == null) {
            http.httpBasic(withDefaults()).formLogin(withDefaults());
        } else {
            http.oauth2ResourceServer(server -> server.jwt(jwt -> jwt.decoder(jwtDecoder)));
        }
        return http.build();
    }

    private AuthenticationEntryPoint bearerEntryPoint(JsonMapper jsonMapper) {
        BearerTokenAuthenticationEntryPoint bearerEntryPoint = new BearerTokenAuthenticationEntryPoint();
        return (request, response, failure) -> {
            bearerEntryPoint.commence(request, response, failure);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            jsonMapper.writeValue(response.getOutputStream(),
                    ErrorResponse.of("UNAUTHORIZED", "유효한 액세스 토큰이 필요합니다."));
        };
    }
}
