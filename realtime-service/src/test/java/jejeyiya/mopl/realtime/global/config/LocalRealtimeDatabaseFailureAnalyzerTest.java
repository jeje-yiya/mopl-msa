package jejeyiya.mopl.realtime.global.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

/** MySQL 인증 오류와 스키마 준비 오류의 안내를 검증합니다. */
class LocalRealtimeDatabaseFailureAnalyzerTest {

    @Test
    void 인증에_실패하면_기존_비밀번호_확인과_별도_재설정을_안내한다() {
        // given
        var cause = new SQLException("Access denied", "28000", 1045);

        // when
        var analysis = analyzer().analyze(cause, cause);

        // then
        assertThat(analysis.getAction()).contains("current MySQL password", "reset the password", "If the account does not exist");
    }

    @Test
    void 스키마가_없으면_준비_스크립트를_안내한다() {
        // given
        var cause = new SQLException("Unknown database", "42000", 1049);

        // when
        var analysis = analyzer().analyze(cause, cause);

        // then
        assertThat(analysis.getAction()).contains("prepare-realtime.sh").doesNotContain("reset the password");
    }

    @Test
    void 전용_스키마와_계정_이름을_바꾸면_해당_이름으로_복구를_안내한다() {
        // given
        var environment = new MockEnvironment()
                .withProperty("REALTIME_DB_NAME", "realtime_dev")
                .withProperty("REALTIME_DB_ACCOUNT", "realtime_user")
                .withProperty("spring.datasource.url", "jdbc:mysql://127.0.0.1:3307/realtime_dev")
                .withProperty("spring.datasource.username", "realtime_user");
        environment.setActiveProfiles("dev");
        var cause = new SQLException("Access denied", "28000", 1045);

        // when
        var analysis = new LocalRealtimeDatabaseFailureAnalyzer(environment).analyze(cause, cause);

        // then
        assertThat(analysis.getDescription()).contains("realtime_dev");
        assertThat(analysis.getAction()).contains("'realtime_user'@'%'");
    }

    private LocalRealtimeDatabaseFailureAnalyzer analyzer() {
        var environment = new MockEnvironment()
                .withProperty("spring.datasource.url", "jdbc:mysql://127.0.0.1:3307/mopl_realtime")
                .withProperty("spring.datasource.username", "mopl_realtime");
        environment.setActiveProfiles("dev");
        return new LocalRealtimeDatabaseFailureAnalyzer(environment);
    }
}
