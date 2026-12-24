package jejeyiya.mopl.realtime.domain.conversation.service;

import java.util.UUID;
import jejeyiya.mopl.realtime.client.user.UserServiceClient;
import jejeyiya.mopl.realtime.domain.conversation.dto.response.ConversationDto;
import jejeyiya.mopl.realtime.domain.conversation.entity.Conversation;
import jejeyiya.mopl.realtime.domain.conversation.repository.ConversationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class ConversationService {

    private final ConversationRepository conversations;
    private final UserServiceClient users;

    public ConversationDto create(UUID requesterId, UUID withUserId, String accessToken) {
        if (requesterId.equals(withUserId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "자기 자신과는 대화를 생성할 수 없습니다.");
        }
        var partner = users.findUser(withUserId, accessToken);
        // BINARY(16)의 정렬 순서에 맞춰 양방향 요청을 같은 참여자 쌍으로 저장한다.
        boolean requesterFirst = requesterId.toString().compareTo(withUserId.toString()) < 0;
        UUID first = requesterFirst ? requesterId : withUserId;
        UUID second = requesterFirst ? withUserId : requesterId;
        try {
            Conversation saved = conversations.saveAndFlush(new Conversation(first, second));
            return new ConversationDto(saved.getId(), partner, null, false);
        } catch (DataIntegrityViolationException ex) {
            // 저장 트랜잭션이 롤백된 뒤 실제로 같은 쌍이 존재하는 경우만 중복으로 처리한다.
            if (conversations.existsByFirstUserIdAndSecondUserId(first, second)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "이미 존재하는 대화입니다.");
            }
            throw ex;
        }
    }
}
