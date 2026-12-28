package jejeyiya.mopl.realtime.global.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;

import java.time.LocalDateTime;

@MappedSuperclass
@Getter
public abstract class CreateEntity extends BaseEntity {

    @Column(updatable = false)
    private LocalDateTime createdAt;
}
