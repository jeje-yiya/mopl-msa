package jejeyiya.mopl.user.domain.user.dto.response;

import jejeyiya.mopl.user.domain.user.entity.User;
import jejeyiya.mopl.user.domain.user.entity.UserRole;

import java.time.LocalDateTime;
import java.util.UUID;

public record UserDto(
        UUID id,
        String name,
        String email,
        String profileImageUrl,
        UserRole role,
        boolean locked,
        LocalDateTime createdAt
) {

    public static UserDto from(User user) {
        return new UserDto(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getProfileImageUrl(),
                user.getRole(),
                user.isLocked(),
                user.getCreatedAt()
        );
    }
}
