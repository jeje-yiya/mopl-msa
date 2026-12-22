package jejeyiya.mopl.content.content.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(name = "reviews")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@EntityListeners(AuditingEntityListener.class)
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "content_id", nullable = false)
    private Content content;

    @Column(nullable = false)
    private UUID authorId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String text;

    @Column(nullable = false, precision = 3, scale = 2)
    private BigDecimal rating;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private Instant updatedAt;

    private Review(
        Content content,
        UUID authorId,
        String text,
        BigDecimal rating
    ) {
        this.content = content;
        this.authorId = authorId;
        this.text = text;
        this.rating = rating;
    }

    public static Review create(
        Content content,
        UUID authorId,
        String text,
        BigDecimal rating
    ) {
        return new Review(content, authorId, text, rating);
    }

    public void update(String text, BigDecimal rating) {
        this.text = text;
        this.rating = rating;
    }
}