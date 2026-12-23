package jejeyiya.mopl.realtime.domain.conversation.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import jejeyiya.mopl.realtime.domain.conversation.dto.request.ConversationCreateRequest;
import jejeyiya.mopl.realtime.domain.conversation.dto.response.ConversationDto;
import jejeyiya.mopl.realtime.domain.conversation.service.ConversationService;
import jejeyiya.mopl.realtime.global.exception.ErrorResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequiredArgsConstructor
public class ConversationController {

    private final ConversationService service;

    @Operation(operationId = "createConversation", summary = "대화 생성", tags = "다이렉트 메시지")
    @ApiResponse(responseCode = "200", description = "성공")
    @ApiResponse(responseCode = "400", description = "잘못된 요청", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "401", description = "인증 오류", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "500", description = "서버 오류", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping(value = "/api/conversations", consumes = "application/json", produces = "application/json")
    ConversationDto create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ConversationCreateRequest request) {
        return service.create(requesterId(jwt), request.withUserId(), jwt.getTokenValue());
    }

    private UUID requesterId(Jwt jwt) {
        String subject = jwt.getSubject();
        if (subject != null) {
            try {
                UUID id = UUID.fromString(subject);
                if (id.toString().equalsIgnoreCase(subject)) {
                    return id;
                }
            } catch (IllegalArgumentException ignored) {
                // The issuer must identify the caller by user UUID.
            }
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "사용자 ID를 확인할 수 없습니다.");
    }
}
