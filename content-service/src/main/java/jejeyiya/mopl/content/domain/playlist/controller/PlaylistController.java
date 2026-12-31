package jejeyiya.mopl.content.domain.playlist.controller;

import jakarta.validation.Valid;
import jejeyiya.mopl.content.domain.playlist.dto.request.PlaylistCreateRequest;
import jejeyiya.mopl.content.domain.playlist.dto.response.PlaylistDto;
import jejeyiya.mopl.content.domain.playlist.service.PlaylistService;
import jejeyiya.mopl.content.integration.user.dto.UserSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/playlists")
public class PlaylistController {

    private final PlaylistService playlistService;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PlaylistDto> create(
            @Valid @RequestBody PlaylistCreateRequest request,
            @AuthenticationPrincipal(errorOnInvalidType = true) UserSummary owner
    ) {
        PlaylistDto response = playlistService.create(request, owner);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
