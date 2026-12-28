package jejeyiya.mopl.realtime.domain.notification.entity;

import jakarta.persistence.*;
import jejeyiya.mopl.realtime.global.entity.CreateEntity;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;
import java.util.UUID;

@Entity
@Getter
@Table(name = "notifications")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification extends CreateEntity {

    @Column(nullable = false, columnDefinition = "BINARY(16)")
    private UUID receiverId;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String content;

    @Enumerated(value = EnumType.STRING)
    @Column(nullable = false)
    private Level level;

    @Builder
    private Notification(UUID receiverId, String title, String content, Level level) {
        this.receiverId = Objects.requireNonNull(receiverId, "receiverId is required");
        this.title = Objects.requireNonNull(title, "title is required");
        this.content = Objects.requireNonNull(content, "content is required");
        this.level = Objects.requireNonNull(level, "level is required");
    }

    /** 수신자 ID, 제목, 본문, 등급이 모두 있는 경우에만 알림을 생성합니다. */
    public static Notification create(UUID receiverId, String title, String content, Level level) {
        return Notification.builder()
                .receiverId(receiverId)
                .title(title)
                .content(content)
                .level(level)
                .build();
    }
}
