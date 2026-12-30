package jejeyiya.mopl.user.domain.auth.dto.response;

import jejeyiya.mopl.user.domain.user.dto.response.UserDto;

public record JwtDto(
        UserDto userDto,
        String accessToken
) {
}
