package jejeyiya.mopl.realtime.global.config;

import java.sql.SQLException;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.diagnostics.AbstractFailureAnalyzer;
import org.springframework.boot.diagnostics.FailureAnalysis;
import org.springframework.core.env.Environment;

/**
 * 로컬 개발용 MySQL의 데이터베이스 또는 계정 문제로 기동에 실패하면 준비 명령을 안내합니다.
 */
@RequiredArgsConstructor
class LocalRealtimeDatabaseFailureAnalyzer extends AbstractFailureAnalyzer<SQLException> {

    private static final int MYSQL_DATABASE_ACCESS_DENIED = 1044;
    private static final int MYSQL_LOGIN_DENIED = 1045;
    private static final int MYSQL_UNKNOWN_DATABASE = 1049;
    private static final Pattern LOCAL_REALTIME_URL = Pattern.compile(
            "jdbc:mysql://(?:localhost|127\\.0\\.0\\.1)(?::\\d+)?/mopl_realtime(?:\\?.*)?"
    );

    private final Environment environment;

    @Override
    protected FailureAnalysis analyze(Throwable rootFailure, SQLException cause) {
        if (!environment.matchesProfiles("dev & !prod")
                || !LOCAL_REALTIME_URL.matcher(environment.getProperty("spring.datasource.url", "")).matches()
                || !"mopl_realtime".equals(environment.getProperty("spring.datasource.username"))) {
            return null;
        }

        return switch (cause.getErrorCode()) {
            case MYSQL_DATABASE_ACCESS_DENIED, MYSQL_LOGIN_DENIED, MYSQL_UNKNOWN_DATABASE -> new FailureAnalysis(
                    "The dev profile could not connect to the local MySQL database mopl_realtime using its dedicated account.",
                    """
                    From the repository root, run:

                        bash realtime-service/scripts/mysql/prepare-realtime.sh

                    Use the same REALTIME_DB_PASSWORD for the preparation command and the dev profile, then restart the service.
                    """,
                    cause
            );
            default -> null;
        };
    }
}
