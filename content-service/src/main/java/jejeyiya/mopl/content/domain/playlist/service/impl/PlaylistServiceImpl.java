package jejeyiya.mopl.content.domain.playlist.service.impl;

import jejeyiya.mopl.content.domain.playlist.dto.request.PlaylistCreateRequest;
import jejeyiya.mopl.content.domain.playlist.dto.response.PlaylistDto;
import jejeyiya.mopl.content.domain.playlist.entity.Playlist;
import jejeyiya.mopl.content.domain.playlist.exception.InvalidPlaylistOwnerException;
import jejeyiya.mopl.content.domain.playlist.mapper.PlaylistMapper;
import jejeyiya.mopl.content.domain.playlist.repository.PlaylistRepository;
import jejeyiya.mopl.content.domain.playlist.service.PlaylistService;
import jejeyiya.mopl.content.integration.user.dto.UserSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PlaylistServiceImpl implements PlaylistService {

    private final PlaylistRepository playlistRepository;
    private final PlaylistMapper playlistMapper;

    @Override
    @Transactional
    public PlaylistDto create(PlaylistCreateRequest request, UserSummary owner) {

        if (owner == null || owner.userId() == null || owner.name() == null || owner.name().isBlank()) {
            throw new InvalidPlaylistOwnerException();
        }

        Playlist saved = playlistRepository.save(Playlist.create(owner.userId(), request.title(), request.description()));

        return playlistMapper.toDto(saved, owner);
    }
}
