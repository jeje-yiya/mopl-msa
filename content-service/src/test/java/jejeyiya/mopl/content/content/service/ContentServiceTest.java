package jejeyiya.mopl.content.content.service;

import jejeyiya.mopl.content.content.dto.request.ContentCreateRequest;
import jejeyiya.mopl.content.content.dto.request.ContentUpdateRequest;
import jejeyiya.mopl.content.content.entity.Content;
import jejeyiya.mopl.content.content.entity.ContentType;
import jejeyiya.mopl.content.content.mapper.ContentMapper;
import jejeyiya.mopl.content.content.repository.ContentRepository;
import jejeyiya.mopl.content.global.exception.ErrorCode;
import jejeyiya.mopl.content.global.exception.MoplException;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContentServiceTest {

    @Mock
    private ContentRepository contentRepository;

    @Mock
    private ContentMapper contentMapper;

    @InjectMocks
    private ContentService contentService;

    private final UUID contentId = UUID.randomUUID();

    @Test
    @DisplayName("관리자 직접 등록 시 콘텐츠를 저장한다")
    void createContent() {
        ContentCreateRequest request = new ContentCreateRequest(
            ContentType.MOVIE, "테스트 영화", "영화 설명", Set.of("액션")
        );

        when(contentRepository.save(any(Content.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        contentService.create(request, "https://example.com/image.jpg");

        ArgumentCaptor<Content> captor = ArgumentCaptor.forClass(Content.class);
        verify(contentRepository).save(captor.capture());

        Content saved = captor.getValue();

        assertThat(saved.getTitle()).isEqualTo("테스트 영화");
        assertThat(saved.getSource()).isNull();
        assertThat(saved.getExternalId()).isNull();
        assertThat(saved.getReviewCount()).isZero();

        verify(contentMapper).toDto(saved, 0L);
    }

    @Test
    @DisplayName("썸네일이 비어 있으면 콘텐츠 등록을 거부한다")
    void rejectEmptyThumbnail() {
        ContentCreateRequest request = new ContentCreateRequest(
            ContentType.MOVIE, "테스트 영화", "영화 설명", Set.of()
        );

        assertThatThrownBy(() -> contentService.create(request, " "))
            .isInstanceOfSatisfying(MoplException.class, ex ->
                assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_INPUT_VALUE));

        verifyNoInteractions(contentRepository, contentMapper);
    }

    @Test
    @DisplayName("콘텐츠를 단건 조회한다")
    void findContent() {
        Content content = createContentFixture();

        when(contentRepository.findByIdAndDeletedAtIsNull(contentId))
            .thenReturn(Optional.of(content));

        contentService.find(contentId, 5L);

        verify(contentMapper).toDto(content, 5L);
    }

    @Test
    @DisplayName("조회 가능한 콘텐츠가 없으면 예외가 발생한다")
    void contentNotFound() {
        when(contentRepository.findByIdAndDeletedAtIsNull(contentId))
            .thenReturn(Optional.empty());

        assertThatThrownBy(() -> contentService.find(contentId, 0L))
            .isInstanceOfSatisfying(MoplException.class, ex ->
                assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.CONTENT_NOT_FOUND));
    }

    @Test
    @DisplayName("콘텐츠 수정 시 누락된 필드는 기존 값을 유지한다")
    void updateContent() {
        Content content = createContentFixture();

        when(contentRepository.findForUpdateByIdAndDeletedAtIsNull(contentId))
            .thenReturn(Optional.of(content));

        ContentUpdateRequest request = new ContentUpdateRequest(
            "수정된 제목", null, null
        );

        contentService.update(contentId, request, null, 0L);

        assertThat(content.getTitle()).isEqualTo("수정된 제목");
        assertThat(content.getDescription()).isEqualTo("기존 설명");
        assertThat(content.getThumbnailUrl())
            .isEqualTo("https://example.com/image.jpg");
        assertThat(content.getTags()).containsExactly("액션");
    }

    @Test
    @DisplayName("빈 태그 목록으로 수정하면 기존 태그를 제거한다")
    void clearTags() {
        Content content = createContentFixture();

        when(contentRepository.findForUpdateByIdAndDeletedAtIsNull(contentId))
            .thenReturn(Optional.of(content));

        ContentUpdateRequest request = new ContentUpdateRequest(
            null, null, Set.of()
        );

        contentService.update(contentId, request, null, 0L);

        assertThat(content.getTags()).isEmpty();
    }

    @Test
    @DisplayName("콘텐츠 삭제 시 삭제 시각을 기록한다")
    void deleteContent() {
        Content content = createContentFixture();

        when(contentRepository.findForUpdateByIdAndDeletedAtIsNull(contentId))
            .thenReturn(Optional.of(content));

        contentService.delete(contentId);

        assertThat(content.getDeletedAt()).isNotNull();
    }

    private Content createContentFixture() {
        return Content.create(
            ContentType.MOVIE,
            "기존 제목",
            "기존 설명",
            "https://example.com/image.jpg",
            Set.of("액션"),
            null,
            null
        );
    }
}
