package jejeyiya.mopl.content.content.service;

import jejeyiya.mopl.content.content.dto.request.ContentCreateRequest;
import jejeyiya.mopl.content.content.dto.request.ContentUpdateRequest;
import jejeyiya.mopl.content.content.dto.response.ContentDto;
import jejeyiya.mopl.content.content.entity.Content;
import jejeyiya.mopl.content.content.mapper.ContentMapper;
import jejeyiya.mopl.content.content.repository.ContentRepository;
import jejeyiya.mopl.content.global.exception.ErrorCode;
import jejeyiya.mopl.content.global.exception.MoplException;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ContentService {

    private final ContentRepository contentRepository;
    private final ContentMapper contentMapper;

    @Transactional
    public ContentDto create(
        ContentCreateRequest request,
        String thumbnailUrl
    ) {
        validateThumbnail(thumbnailUrl);

        Content content = Content.create(
            request.type(),
            request.title(),
            request.description(),
            thumbnailUrl,
            request.tags(),
            null,
            null
        );

        return contentMapper.toDto(contentRepository.save(content), 0L);
    }

    public ContentDto find(UUID contentId, long watcherCount) {
        Content content = contentRepository.findByIdAndDeletedAtIsNull(contentId)
            .orElseThrow(() -> new MoplException(ErrorCode.CONTENT_NOT_FOUND));

        return contentMapper.toDto(content, watcherCount);
    }

    @Transactional
    public ContentDto update(
        UUID contentId,
        ContentUpdateRequest request,
        String thumbnailUrl,
        long watcherCount
    ) {
        Content content = findForUpdate(contentId);

        if (thumbnailUrl != null) {
            validateThumbnail(thumbnailUrl);
        }

        content.update(
            request.title() != null ? request.title() : content.getTitle(),
            request.description() != null ? request.description() : content.getDescription(),
            thumbnailUrl != null ? thumbnailUrl : content.getThumbnailUrl(),
            request.tags() != null ? request.tags() : content.getTags()
        );

        return contentMapper.toDto(content, watcherCount);
    }

    @Transactional
    public void delete(UUID contentId) {
        Content content = findForUpdate(contentId);
        content.softDelete(Instant.now());
    }

    private Content findForUpdate(UUID contentId) {
        return contentRepository.findForUpdateByIdAndDeletedAtIsNull(contentId)
            .orElseThrow(() -> new MoplException(ErrorCode.CONTENT_NOT_FOUND));
    }

    private void validateThumbnail(String thumbnailUrl) {
        if (!StringUtils.hasText(thumbnailUrl)) {
            throw new MoplException(ErrorCode.INVALID_INPUT_VALUE);
        }
    }
}
