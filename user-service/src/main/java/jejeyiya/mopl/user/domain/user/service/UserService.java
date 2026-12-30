package jejeyiya.mopl.user.domain.user.service;

import jejeyiya.mopl.user.domain.user.dto.request.UserCreateRequest;
import jejeyiya.mopl.user.domain.user.dto.response.UserDto;

import java.util.UUID;

public interface UserService {
    UserDto create(UserCreateRequest request);

    boolean exists(UUID userId);
}
