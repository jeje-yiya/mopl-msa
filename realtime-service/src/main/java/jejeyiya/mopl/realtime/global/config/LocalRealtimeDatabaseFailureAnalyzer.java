package jejeyiya.mopl.realtime.global.config;

import java.sql.SQLException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.diagnostics.AbstractFailureAnalyzer;
import org.springframework.boot.diagnostics.FailureAnalysis;
import org.springframework.core.env.Environment;

/**
 * 로컬 개발용 MySQL의 오류 유형에 따라 스키마 준비 또는 계정 인증 복구를 안내합니다.
 */
@RequiredArgsConstructor
class LocalRealtimeDatabaseFailureAnalyzer extends AbstractFailureAnalyzer<SQLException> {

    private static final int MYSQL_DATABASE_ACCESS_DENIED = 1044;
    private static final int MYSQL_LOGIN_DENIED = 1045;
    private static final int MYSQL_UNKNOWN_DATABASE = 1049;
    private static final Pattern LOCAL_REALTIME_URL = Pattern.compile(
            "jdbc:mysql://(?:localhost|127\\.0\\.0\\.1)(?::\\d+)?/([^/?]+)(?:\\?.*)?"
    );

    private final Environment environment;

    @Override
    protected FailureAnalysis analyze(Throwable rootFailure, SQLException cause) {

        if (!environment.matchesProfiles("dev & !prod")) {
            return null;
        }

        String database = environment.getProperty("REALTIME_DB_NAME", "mopl_realtime");
        String username = environment.getProperty("REALTIME_DB_ACCOUNT", "mopl_realtime");
        Matcher url = LOCAL_REALTIME_URL.matcher(environment.getProperty("spring.datasource.url", ""));

        if (!url.matches() || !database.equals(url.group(1))
                || !username.equals(environment.getProperty("spring.datasource.username"))) {
            return null;
        }

        String action = switch (cause.getErrorCode()) {
            case MYSQL_LOGIN_DENIED -> """
                    If the %1$s account already exists, set REALTIME_DB_PASSWORD to its current MySQL password.
                    To use a new password, reset the password for '%1$s'@'%%' in MySQL first, then update REALTIME_DB_PASSWORD.
                    If the account does not exist, run bash realtime-service/scripts/mysql/prepare-realtime.sh.
                    """.formatted(username);
            case MYSQL_DATABASE_ACCESS_DENIED, MYSQL_UNKNOWN_DATABASE -> """
                    From the repository root, run:

                        bash realtime-service/scripts/mysql/prepare-realtime.sh

                    Use the same REALTIME_DB_PASSWORD for the preparation command and the dev profile, then restart the service.
                    """;
            default -> null;
        };
        return action == null ? null : new FailureAnalysis(
                "The dev profile could not connect to the local MySQL database %s using its dedicated account.".formatted(database),
                action,
                cause
        );
    }
}
