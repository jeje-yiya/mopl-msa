package jejeyiya.mopl.content.content.mapper;

import jejeyiya.mopl.content.content.dto.response.ContentDto;
import jejeyiya.mopl.content.content.entity.Content;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(
    componentModel = "spring",
    unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface ContentMapper {

    @Mapping(target = "watcherCount", source = "watcherCount")
    ContentDto toDto(Content content, long watcherCount);
}