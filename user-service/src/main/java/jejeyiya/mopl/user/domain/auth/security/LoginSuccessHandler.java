package jejeyiya.mopl.user.domain.auth.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jejeyiya.mopl.user.domain.auth.dto.response.JwtDto;
import jejeyiya.mopl.user.domain.user.dto.response.UserDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final JwtTokenProvider jwtTokenProvider;
    private final JsonMapper jsonMapper;
    private final ActiveLoginStore activeLoginStore;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException, ServletException {

        LoginPrincipal principal = (LoginPrincipal) authentication.getPrincipal();
        UserDto user = principal.getUserDto();

        UUID loginId = UUID.randomUUID();
        Jwt accessToken = jwtTokenProvider.createAccessToken(user.id(), user.role(), loginId);

        Duration ttl = Duration.between(Instant.now(), accessToken.getExpiresAt());
        activeLoginStore.activate(user.id(), loginId, ttl);

        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        jsonMapper.writeValue(response.getOutputStream(), new JwtDto(user, accessToken.getTokenValue()));
    }
}
