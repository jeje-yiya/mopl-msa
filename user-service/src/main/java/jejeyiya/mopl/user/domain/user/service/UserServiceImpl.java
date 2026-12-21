package jejeyiya.mopl.user.domain.user.service;

import jejeyiya.mopl.user.domain.user.dto.request.UserCreateRequest;
import jejeyiya.mopl.user.domain.user.dto.response.UserDto;
import jejeyiya.mopl.user.domain.user.entity.User;
import jejeyiya.mopl.user.domain.user.exception.DuplicateEmailException;
import jejeyiya.mopl.user.domain.user.repository.UserRepository;
import jejeyiya.mopl.user.global.exception.ErrorCode;
import jejeyiya.mopl.user.global.exception.MoplException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public UserDto create(UserCreateRequest request) {
        if(userRepository.existsByEmail(request.email())) {
            throw new DuplicateEmailException();
        }

        String password = request.password();
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new MoplException(ErrorCode.INVALID_INPUT_VALUE);
        }

        String encoded = passwordEncoder.encode(password);
        User user = User.create(request.name(), request.email(), encoded);
        User savedUser = userRepository.save(user);

        return UserDto.from(savedUser);
    }
}
