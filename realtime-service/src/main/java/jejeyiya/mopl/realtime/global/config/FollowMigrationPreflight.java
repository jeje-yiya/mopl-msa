package jejeyiya.mopl.realtime.global.config;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.flywaydb.core.api.FlywayException;
import org.flywaydb.core.api.MigrationVersion;
import org.flywaydb.core.api.callback.BaseCallback;
import org.flywaydb.core.api.callback.Context;
import org.flywaydb.core.api.callback.Event;
import org.springframework.stereotype.Component;

/**
 * 유니크 인덱스를 추가하기 전에 기존 팔로우 관계의 중복을 확인합니다.
 */
@Component
class FollowMigrationPreflight extends BaseCallback {

    private static final MigrationVersion UNIQUE_PAIR_VERSION = MigrationVersion.fromVersion("202612291200");
    private static final String FIND_DUPLICATE_PAIR = """
            SELECT 1 FROM follows GROUP BY follower_id, followee_id HAVING COUNT(*) > 1 LIMIT 1
            """;

    @Override
    public boolean supports(Event event, Context context) {
        return event == Event.BEFORE_EACH_MIGRATE
                && UNIQUE_PAIR_VERSION.equals(context.getMigrationInfo().getVersion());
    }

    @Override
    public void handle(Event event, Context context) {
        try (Statement statement = context.getConnection().createStatement();
             ResultSet rows = statement.executeQuery(FIND_DUPLICATE_PAIR)) {
            if (rows.next()) {
                throw new FlywayException("follows 테이블의 중복 팔로우 관계를 정리한 뒤 서비스를 다시 시작하세요.");
            }
        } catch (SQLException exception) {
            throw new FlywayException("마이그레이션 전에 팔로우 관계의 중복 여부를 확인하지 못했습니다.", exception);
        }
    }
}
