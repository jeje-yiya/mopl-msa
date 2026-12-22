package jejeyiya.mopl.content.content.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.GeneratedColumn;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(name = "contents")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@EntityListeners(AuditingEntityListener.class)
public class Content {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ContentType type;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String thumbnailUrl;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal ratingSum = BigDecimal.ZERO;

    @Column(nullable = false)
    private Long reviewCount = 0L;

    @GeneratedColumn(
        "CASE WHEN review_count = 0 THEN 0 ELSE rating_sum / review_count END"
    )
    @Column(
        nullable = false,
        precision = 5,
        scale = 4,
        insertable = false,
        updatable = false
    )
    private BigDecimal averageRating = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private ContentSource source;

    @Column(length = 100)
    private String externalId;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
        name = "content_tags",
        joinColumns = @JoinColumn(name = "content_id")
    )
    @Column(name = "tag", nullable = false, length = 100)
    private Set<String> tags = new HashSet<>();

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private Instant updatedAt;

    private Instant deletedAt;

    private Content(
        ContentType type,
        String title,
        String description,
        String thumbnailUrl,
        Set<String> tags,
        ContentSource source,
        String externalId
    ) {
        this.type = type;
        this.title = title;
        this.description = description;
        this.thumbnailUrl = thumbnailUrl;
        this.tags.addAll(tags);
        this.source = source;
        this.externalId = externalId;
    }

    public static Content create(
        ContentType type,
        String title,
        String description,
        String thumbnailUrl,
        Set<String> tags,
        ContentSource source,
        String externalId
    ) {
        return new Content(
            type, title, description, thumbnailUrl,
            tags, source, externalId
        );
    }

    public void update(
        String title,
        String description,
        String thumbnailUrl,
        Set<String> tags
    ) {
        this.title = title;
        this.description = description;
        this.thumbnailUrl = thumbnailUrl;

        Set<String> newTags = new HashSet<>(tags);
        this.tags.clear();
        this.tags.addAll(newTags);
    }

    public void softDelete(Instant now) {
        this.deletedAt = now;
    }
}