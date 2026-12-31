package jejeyiya.mopl.content.domain.playlist.service;

import jejeyiya.mopl.content.domain.playlist.dto.request.PlaylistCreateRequest;
import jejeyiya.mopl.content.domain.playlist.dto.response.PlaylistDto;
import jejeyiya.mopl.content.integration.user.dto.UserSummary;

public interface PlaylistService {

    PlaylistDto create(PlaylistCreateRequest request, UserSummary owner);
}
