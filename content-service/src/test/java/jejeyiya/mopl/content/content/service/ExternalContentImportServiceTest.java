package jejeyiya.mopl.content.content.service;

import jejeyiya.mopl.content.content.dto.ExternalContentCandidate;
import jejeyiya.mopl.content.content.dto.request.ContentUpdateRequest;
import jejeyiya.mopl.content.content.entity.Content;
import jejeyiya.mopl.content.content.entity.ContentSource;
import jejeyiya.mopl.content.content.entity.ContentType;
import jejeyiya.mopl.content.content.repository.ContentRepository;
import jejeyiya.mopl.content.global.exception.MoplException;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static jejeyiya.mopl.content.content.service.ExternalContentImportService.ImportResult.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class ExternalContentImportServiceTest {

    @Autowired
    private ExternalContentImportService importService;

    @Autowired
    private ContentRepository contentRepository;

    @Autowired
    private ContentService contentService;

    private final String externalId = UUID.randomUUID().toString();

    @AfterEach
    void cleanUp() {
        contentRepository.findBySourceAndTypeAndExternalId(
            ContentSource.TMDB, ContentType.MOVIE, externalId
        ).ifPresent(content ->
            contentRepository.deleteById(content.getId())
        );
    }

    @Test
    @DisplayName("신규 외부 콘텐츠를 저장한다")
    void importNewContent() {
        assertThat(importService.importOne(candidate("외부 영화")))
            .isEqualTo(IMPORTED);

        Content content = findContent();

        assertThat(content.getTitle()).isEqualTo("외부 영화");
        assertThat(content.getSource()).isEqualTo(ContentSource.TMDB);
        assertThat(content.getExternalId()).isEqualTo(externalId);
        assertThat(content.getReviewCount()).isZero();
    }

    @Test
    @DisplayName("중복 수집 시 관리자 수정 데이터를 유지한다")
    void preserveUpdatedContent() {
        importService.importOne(candidate("원본 영화"));

        Content content = findContent();

        contentService.update(
            content.getId(),
            new ContentUpdateRequest(
                "관리자 수정 제목", null, null
            ),
            null,
            0L
        );

        assertThat(importService.importOne(candidate("새 외부 제목")))
            .isEqualTo(DUPLICATE);

        assertThat(findContent().getTitle())
            .isEqualTo("관리자 수정 제목");
    }

    @Test
    @DisplayName("논리 삭제된 콘텐츠는 재수집하지 않는다")
    void skipDeletedContent() {
        importService.importOne(candidate("삭제 대상"));

        Content content = findContent();

        contentService.delete(content.getId());

        assertThat(importService.importOne(candidate("삭제 대상")))
            .isEqualTo(DUPLICATE);

        assertThat(findContent().getDeletedAt()).isNotNull();
    }

    @Test
    @DisplayName("썸네일이 없는 콘텐츠는 수집하지 않는다")
    void skipMissingThumbnail() {
        ExternalContentCandidate candidate = new ExternalContentCandidate(
            ContentSource.TMDB,
            ContentType.MOVIE,
            externalId,
            "썸네일 없는 영화",
            "설명",
            null,
            Set.of()
        );

        assertThat(importService.importOne(candidate))
            .isEqualTo(SKIPPED_NO_THUMBNAIL);

        assertThat(contentRepository.existsBySourceAndTypeAndExternalId(
            ContentSource.TMDB, ContentType.MOVIE, externalId
        )).isFalse();
    }

    @Test
    @DisplayName("필수 외부 식별자가 없으면 저장하지 않는다")
    void rejectMissingExternalId() {
        ExternalContentCandidate candidate = new ExternalContentCandidate(
            ContentSource.TMDB,
            ContentType.MOVIE,
            null,
            "영화",
            "설명",
            "https://example.com/image.jpg",
            Set.of()
        );

        assertThatThrownBy(() -> importService.importOne(candidate))
            .isInstanceOf(MoplException.class);
    }

    private ExternalContentCandidate candidate(String title) {
        return new ExternalContentCandidate(
            ContentSource.TMDB,
            ContentType.MOVIE,
            externalId,
            title,
            "테스트 설명",
            "https://example.com/image.jpg",
            Set.of("액션")
        );
    }

    private Content findContent() {
        return contentRepository.findBySourceAndTypeAndExternalId(
            ContentSource.TMDB, ContentType.MOVIE, externalId
        ).orElseThrow();
    }
}
