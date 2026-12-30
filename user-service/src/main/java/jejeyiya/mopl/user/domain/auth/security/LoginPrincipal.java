package jejeyiya.mopl.user.domain.auth.security;

import jejeyiya.mopl.user.domain.user.dto.response.UserDto;
import jejeyiya.mopl.user.domain.user.entity.User;
import lombok.Getter;
import org.springframework.security.core.authority.AuthorityUtils;

@Getter
public final class LoginPrincipal extends org.springframework.security.core.userdetails.User {

    private final UserDto userDto;

    public LoginPrincipal(User user) {
        super(user.getEmail(), user.getPassword(), true, true, true,
                !user.isLocked(), AuthorityUtils.createAuthorityList("ROLE_" + user.getRole().name()));

        this.userDto = UserDto.from(user);
    }
}
