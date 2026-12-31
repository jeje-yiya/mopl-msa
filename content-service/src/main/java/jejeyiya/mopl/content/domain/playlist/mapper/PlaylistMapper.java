package jejeyiya.mopl.content.domain.playlist.mapper;

import jejeyiya.mopl.content.domain.playlist.dto.response.PlaylistDto;
import jejeyiya.mopl.content.domain.playlist.entity.Playlist;
import jejeyiya.mopl.content.integration.user.dto.UserSummary;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface PlaylistMapper {

    @Mapping(target = "owner", source = "owner")
    @Mapping(target = "subscriberCount", constant = "0L")
    @Mapping(target = "subscribedByMe", constant = "false")
    @Mapping(target = "contents", expression = "java(java.util.List.of())")
    PlaylistDto toDto(Playlist playlist, UserSummary owner);
}
