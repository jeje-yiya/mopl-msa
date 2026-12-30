package jejeyiya.mopl.realtime.domain.follow.controller;

import jakarta.validation.Valid;
import java.util.UUID;
import jejeyiya.mopl.realtime.domain.follow.dto.FollowDto;
import jejeyiya.mopl.realtime.domain.follow.dto.FollowRequest;
import jejeyiya.mopl.realtime.domain.follow.exception.FollowRegistrationException;
import jejeyiya.mopl.realtime.domain.follow.service.FollowService;
import jejeyiya.mopl.realtime.global.client.UserServiceUnavailableException;
import jejeyiya.mopl.realtime.global.exception.ErrorResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.BearerTokenErrorCodes;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Slf4j
public class FollowController {

    public static final String FOLLOWS_PATH = "/api/follows";
    private static final OAuth2Error INVALID_TOKEN = new OAuth2Error(BearerTokenErrorCodes.INVALID_TOKEN);
    private static final String INVALID_SUBJECT_MESSAGE = "액세스 토큰의 사용자 ID는 UUID 형식이어야 합니다.";

    private final FollowService followService;

    /**
     * 검증된 JWT의 사용자 UUID로 요청 본문의 팔로우 대상과 관계를 생성합니다.
     */
    @PostMapping(path = FOLLOWS_PATH, consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public FollowDto register(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody FollowRequest request) {
        return followService.register(followerId(jwt), request.followeeId(), jwt.getTokenValue());
    }

    @ExceptionHandler(FollowRegistrationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorResponse handleRegistrationError(FollowRegistrationException exception) {
        return ErrorResponse.of(exception.getCode(), exception.getMessage());
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorResponse handleInvalidRequest() {
        return ErrorResponse.of("INVALID_INPUT_VALUE", "올바른 팔로우 대상 ID가 필요합니다.");
    }

    @ExceptionHandler(UserServiceUnavailableException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    ErrorResponse handleUserServiceUnavailable(UserServiceUnavailableException exception) {
        log.warn("팔로우 대상 조회에 실패했습니다. {}", exception.getMessage());
        return ErrorResponse.of("USER_SERVICE_UNAVAILABLE", "현재 사용자를 확인할 수 없습니다.");
    }

    private UUID followerId(Jwt jwt) {
        String subject = jwt == null ? null : jwt.getSubject();
        if (subject != null) {
            try {
                UUID id = UUID.fromString(subject);
                if (id.toString().equalsIgnoreCase(subject)) {
                    return id;
                }
            } catch (IllegalArgumentException exception) {
                throw new OAuth2AuthenticationException(INVALID_TOKEN, INVALID_SUBJECT_MESSAGE, exception);
            }
        }
        throw new OAuth2AuthenticationException(INVALID_TOKEN, INVALID_SUBJECT_MESSAGE);
    }
}
