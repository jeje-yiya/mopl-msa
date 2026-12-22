package jejeyiya.mopl.content.content.mapper;

import jejeyiya.mopl.content.content.dto.response.ReviewDto;
import jejeyiya.mopl.content.content.dto.response.UserSummary;
import jejeyiya.mopl.content.content.entity.Review;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(
    componentModel = "spring",
    unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface ReviewMapper {

    @Mapping(target = "contentId", source = "review.content.id")
    @Mapping(target = "author", source = "author")
    ReviewDto toDto(Review review, UserSummary author);
}