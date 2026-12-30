package jejeyiya.mopl.user.domain.auth.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jejeyiya.mopl.user.global.exception.ErrorCode;
import jejeyiya.mopl.user.global.exception.ErrorResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class LoginFailureHandler implements AuthenticationFailureHandler {

    private final JsonMapper jsonMapper;

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
            throws IOException, ServletException {

        boolean missingUsername = request.getParameter("username") == null;
        boolean missingPassword = request.getParameter("password") == null;

        ErrorCode errorCode;
        if (missingUsername || missingPassword) {
            errorCode = ErrorCode.INVALID_INPUT_VALUE;
        } else if (exception instanceof AuthenticationServiceException) {
            errorCode = ErrorCode.INTERNAL_SERVER_ERROR;
        } else {
            errorCode = ErrorCode.AUTHENTICATION_FAILED;
        }

        response.setStatus(errorCode.getHttpStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        jsonMapper.writeValue(response.getOutputStream(), ErrorResponse.from(errorCode));
    }
}
