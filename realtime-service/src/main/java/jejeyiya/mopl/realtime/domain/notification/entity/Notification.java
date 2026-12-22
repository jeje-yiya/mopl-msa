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

    private String title;

    private String content;

    @Enumerated(value = EnumType.STRING)
    private Level level;

    @Builder
    private Notification(UUID receiverId, String title, String content, Level level) {
        this.receiverId = Objects.requireNonNull(receiverId, "receiverId is required");
        this.title = title;
        this.content = content;
        this.level = level;
    }

    /** 수신자 ID를 확인한 뒤 해당 사용자에게 보낼 알림을 생성합니다. */
    public static Notification create(UUID receiverId, String title, String content, Level level) {
        return Notification.builder()
                .receiverId(receiverId)
                .title(title)
                .content(content)
                .level(level)
                .build();
    }
}
