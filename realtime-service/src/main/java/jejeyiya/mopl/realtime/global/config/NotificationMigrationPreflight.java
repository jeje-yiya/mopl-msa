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

/** 알림의 필수 값 누락을 Flyway가 마이그레이션 실패 이력을 기록하기 전에 검사합니다. */
@Component
class NotificationMigrationPreflight extends BaseCallback {

    private static final MigrationVersion REQUIRED_FIELDS_VERSION = MigrationVersion.fromVersion("202612281200");
    private static final String FIND_INCOMPLETE_NOTIFICATION = """
            SELECT 1 FROM notifications WHERE title IS NULL OR content IS NULL OR level IS NULL LIMIT 1
            """;

    @Override
    public boolean supports(Event event, Context context) {
        return event == Event.BEFORE_EACH_MIGRATE
                && REQUIRED_FIELDS_VERSION.equals(context.getMigrationInfo().getVersion());
    }

    @Override
    public void handle(Event event, Context context) {
        try (Statement statement = context.getConnection().createStatement();
             ResultSet rows = statement.executeQuery(FIND_INCOMPLETE_NOTIFICATION)) {
            if (rows.next()) {
                throw new FlywayException("Fill in NULL title, content, or level values in notifications before restarting.");
            }
        } catch (SQLException exception) {
            throw new FlywayException("Could not check required notification fields before migration.", exception);
        }
    }
}
