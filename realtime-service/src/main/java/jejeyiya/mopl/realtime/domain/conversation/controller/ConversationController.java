package jejeyiya.mopl.realtime.domain.conversation.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import jejeyiya.mopl.realtime.domain.conversation.dto.request.ConversationCreateRequest;
import jejeyiya.mopl.realtime.domain.conversation.dto.response.ConversationDto;
import jejeyiya.mopl.realtime.domain.conversation.service.ConversationService;
import jejeyiya.mopl.realtime.global.exception.ErrorResponse;
import jejeyiya.mopl.realtime.global.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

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
    ConversationDto create(@AuthenticationPrincipal CurrentUser user, @Valid @RequestBody ConversationCreateRequest request) {
        return service.create(user.id(), request.withUserId(), user.jwt().getTokenValue());
    }
}
