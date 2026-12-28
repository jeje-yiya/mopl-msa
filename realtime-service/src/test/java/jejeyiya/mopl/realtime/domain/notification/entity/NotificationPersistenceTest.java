package jejeyiya.mopl.realtime.domain.notification.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/** 알림 생성 조건과 저장 시 생성되는 UUID 및 H2 테이블의 기본 키를 검증합니다. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class NotificationPersistenceTest {

    private final EntityManager entityManager;
    private final JdbcTemplate jdbcTemplate;

    @Autowired
    NotificationPersistenceTest(EntityManager entityManager, JdbcTemplate jdbcTemplate) {
        this.entityManager = entityManager;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Test
    void 제목_본문_등급_중_하나라도_누락되면_알림을_생성할_수_없다() {
        // given
        UUID receiverId = UUID.randomUUID();
        String title = "새 팔로워";
        String content = "팔로워가 생겼어요.";
        Level level = Level.INFO;

        // when and then
        assertThatNullPointerException()
                .isThrownBy(() -> Notification.create(receiverId, null, content, level))
                .withMessage("title is required");
        assertThatNullPointerException()
                .isThrownBy(() -> Notification.create(receiverId, title, null, level))
                .withMessage("content is required");
        assertThatNullPointerException()
                .isThrownBy(() -> Notification.create(receiverId, title, content, null))
                .withMessage("level is required");
    }

    @Test
    void 알림을_저장하면_UUID를_생성하고_기본_키로_다시_조회한다() {
        // given
        UUID receiverId = UUID.randomUUID();
        Notification notification = Notification.create(receiverId, "새 팔로워", "팔로워가 생겼어요.", Level.INFO);
        assertThat(notification.getId()).isNull();

        // when
        entityManager.persist(notification);
        entityManager.flush();
        entityManager.clear();

        // then
        UUID id = notification.getId();
        assertThat(id).isNotNull();

        Notification saved = entityManager.find(Notification.class, id);
        assertThat(saved).isNotNull();
        assertThat(saved.getId()).isEqualTo(id);
        assertThat(saved.getReceiverId()).isEqualTo(receiverId);
    }

    @Test
    void 알림_테이블의_기본_키는_ID_컬럼이다() {
        // given
        String tableName = "NOTIFICATIONS";

        // when
        List<String> primaryKeyColumns = jdbcTemplate.queryForList("""
                SELECT keys.column_name
                FROM information_schema.table_constraints constraints
                JOIN information_schema.key_column_usage keys
                    USING (constraint_catalog, constraint_schema, constraint_name)
                WHERE constraints.table_schema = 'PUBLIC'
                  AND constraints.table_name = ?
                  AND constraints.constraint_type = 'PRIMARY KEY'
                """, String.class, tableName);

        // then
        assertThat(primaryKeyColumns).containsExactly("ID");
    }
}
