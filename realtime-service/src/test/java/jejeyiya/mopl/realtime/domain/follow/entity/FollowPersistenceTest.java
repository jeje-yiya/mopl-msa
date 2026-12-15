package jejeyiya.mopl.realtime.domain.follow.entity;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/**
 * 저장 시 생성되는 UUID와 H2의 팔로우 테이블 기본 키를 검증합니다.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class FollowPersistenceTest {

    private final EntityManager entityManager;
    private final JdbcTemplate jdbcTemplate;

    @Autowired
    FollowPersistenceTest(EntityManager entityManager, JdbcTemplate jdbcTemplate) {
        this.entityManager = entityManager;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Test
    void 팔로우를_저장하면_UUID를_생성하고_기본_키로_다시_조회한다() {
        // given
        UUID followerId = UUID.randomUUID();
        UUID followeeId = UUID.randomUUID();
        Follow follow = Follow.create(followerId, followeeId);
        assertThat(follow.getId()).isNull();

        // when
        entityManager.persist(follow);
        entityManager.flush();
        entityManager.clear();

        // then
        UUID id = follow.getId();
        assertThat(id).isNotNull();

        Follow saved = entityManager.find(Follow.class, id);
        assertThat(saved).isNotNull();
        assertThat(saved.getId()).isEqualTo(id);
        assertThat(saved.getFollowerId()).isEqualTo(followerId);
        assertThat(saved.getFolloweeId()).isEqualTo(followeeId);
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void 팔로우_테이블의_기본_키는_ID_컬럼이다() {
        // given
        String tableName = "FOLLOWS";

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
