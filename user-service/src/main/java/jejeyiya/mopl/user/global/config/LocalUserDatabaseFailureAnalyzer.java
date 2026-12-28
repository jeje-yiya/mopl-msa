package jejeyiya.mopl.user.global.config;

import java.sql.SQLException;
import java.util.regex.Pattern;
import org.springframework.boot.diagnostics.AbstractFailureAnalyzer;
import org.springframework.boot.diagnostics.FailureAnalysis;
import org.springframework.core.env.Environment;

class LocalUserDatabaseFailureAnalyzer extends AbstractFailureAnalyzer<SQLException> {

    private static final int MYSQL_DATABASE_ACCESS_DENIED = 1044;
    private static final int MYSQL_LOGIN_DENIED = 1045;
    private static final int MYSQL_UNKNOWN_DATABASE = 1049;
    private static final Pattern LOCAL_USER_URL = Pattern.compile(
            "jdbc:mysql://(?:localhost|127\\.0\\.0\\.1)(?::\\d+)?/mopl_user(?:\\?.*)?"
    );

    private final Environment environment;

    LocalUserDatabaseFailureAnalyzer(Environment environment) {
        this.environment = environment;
    }

    @Override
    protected FailureAnalysis analyze(Throwable rootFailure, SQLException cause) {
        if (!environment.matchesProfiles("dev & !prod")
                || !LOCAL_USER_URL.matcher(environment.getProperty("spring.datasource.url", "")).matches()
                || !"mopl_user".equals(environment.getProperty("spring.datasource.username"))) {
            return null;
        }

        return switch (cause.getErrorCode()) {
            case MYSQL_DATABASE_ACCESS_DENIED, MYSQL_LOGIN_DENIED, MYSQL_UNKNOWN_DATABASE -> new FailureAnalysis(
                    "The dev profile could not connect to the local MySQL database mopl_user using its dedicated account.",
                    """
                    Check USER_DB_PASSWORD in .env, then prepare the local MySQL volume from the repository root:

                        bash user-service/scripts/mysql/prepare-user.sh

                    Restart user-service after the database is ready.
                    """,
                    cause
            );
            default -> null;
        };
    }
}
