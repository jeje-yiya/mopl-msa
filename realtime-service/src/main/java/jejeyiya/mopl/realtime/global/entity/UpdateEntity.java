package jejeyiya.mopl.realtime.global.entity;

import jakarta.persistence.MappedSuperclass;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@MappedSuperclass
public abstract class UpdateEntity extends CreateEntity {

    private LocalDateTime updatedAt;
}
