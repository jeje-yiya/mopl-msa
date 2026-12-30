package jejeyiya.mopl.realtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import jakarta.persistence.EntityManagerFactory;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import jejeyiya.mopl.realtime.domain.follow.entity.Follow;
import jejeyiya.mopl.realtime.domain.follow.exception.FollowRegistrationException;
import jejeyiya.mopl.realtime.domain.follow.repository.FollowRepository;
import jejeyiya.mopl.realtime.domain.follow.service.FollowService;
import jejeyiya.mopl.realtime.domain.notification.entity.Level;
import jejeyiya.mopl.realtime.domain.notification.entity.Notification;
import jejeyiya.mopl.realtime.global.client.UserServiceClient;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/** CI의 임시 MySQL에서 영속성, Flyway 재기동, 이관 SQL을 검증합니다. */
@Tag("mysql-integration")
@ActiveProfiles("mysql-integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = {
    RealtimeMySqlIntegrationTest.DATASOURCE_URL,
    RealtimeMySqlIntegrationTest.DATASOURCE_USERNAME,
    RealtimeMySqlIntegrationTest.DATASOURCE_PASSWORD,
    RealtimeMySqlIntegrationTest.DATASOURCE_DRIVER,
    RealtimeMySqlIntegrationTest.FLYWAY_ENABLED,
    RealtimeMySqlIntegrationTest.HIBERNATE_VALIDATE
})
class RealtimeMySqlIntegrationTest {

    static final String DATASOURCE_URL = "spring.datasource.url=${MOPL_MYSQL_TEST_URL}";
    static final String DATASOURCE_USERNAME = "spring.datasource.username=mopl_realtime";
    static final String DATASOURCE_PASSWORD = "spring.datasource.password=${MOPL_MYSQL_TEST_PASSWORD}";
    static final String DATASOURCE_DRIVER = "spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver";
    static final String FLYWAY_ENABLED = "spring.flyway.enabled=true";
    static final String HIBERNATE_VALIDATE = "spring.jpa.hibernate.ddl-auto=validate";
    private static final String INITIAL_MIGRATION = "db/migration/V202612111730__create_realtime_tables.sql";
    private static final String REQUIRED_USER_IDS_MIGRATION = "db/migration/V202612221500__require_realtime_user_ids.sql";
    private static final String DESTINATION_SCHEMA = "mopl_realtime";
    private static final int MYSQL_TIMEOUT_SECONDS = 20;

    @Test
    void 빈_MySQL에_마이그레이션하고_저장한_엔티티를_같은_DB로_재기동해_조회한다() {
        // given
        var follow = Follow.create(UUID.randomUUID(), UUID.randomUUID());
        var notification = Notification.create(follow.getFolloweeId(), "새 팔로워", "팔로우했습니다.", Level.INFO);

        // when
        try (var application = startApplication();
             var writer = application.getBean(EntityManagerFactory.class).createEntityManager()) {
            var transaction = writer.getTransaction();
            transaction.begin();
            writer.persist(follow);
            writer.persist(notification);
            transaction.commit();
        }

        // then
        try (var restarted = startApplication();
             var reader = restarted.getBean(EntityManagerFactory.class).createEntityManager()) {
            assertThat(reader.find(Follow.class, follow.getId()))
                    .isNotNull()
                    .satisfies(saved -> {
                        assertThat(saved.getFollowerId()).isEqualTo(follow.getFollowerId());
                        assertThat(saved.getFolloweeId()).isEqualTo(follow.getFolloweeId());
                        assertThat(saved.getCreatedAt()).isEqualTo(follow.getCreatedAt());
                    });
            assertThat(reader.find(Notification.class, notification.getId()))
                    .isNotNull()
                    .satisfies(saved -> {
                        assertThat(saved.getReceiverId()).isEqualTo(notification.getReceiverId());
                        assertThat(saved.getTitle()).isEqualTo(notification.getTitle());
                        assertThat(saved.getContent()).isEqualTo(notification.getContent());
                        assertThat(saved.getLevel()).isEqualTo(Level.INFO);
                    });
            assertThat(restarted.getBean(JdbcTemplate.class).queryForObject("""
                    SELECT COUNT(*) FROM flyway_schema_history
                    WHERE version IN ('202612111730', '202612221500', '202612281200', '202612291200') AND success = TRUE
                    """, Integer.class)).isEqualTo(4);
        }
    }

    @Test
    void 이관은_collation이_달라도_반복할_수_있고_두_번째_INSERT_실패_시_롤백한다() throws Exception {
        // given
        var legacySchema = "realtime_legacy_" + UUID.randomUUID().toString().replace("-", "");
        var migration = new ClassPathResource(INITIAL_MIGRATION).getContentAsString(StandardCharsets.UTF_8);
        var copy = Files.readString(Path.of("scripts/mysql/migrate-realtime-data.sql"));
        var existingId = UUID.randomUUID();
        var rejectedId = UUID.randomUUID();
        assertMysql(DESTINATION_SCHEMA, "CREATE DATABASE " + legacySchema
                + " CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;");
        assertMysql(legacySchema, migration);
        assertMysql(legacySchema, legacyRows(existingId));
        assertThat(assertMysql(DESTINATION_SCHEMA, """
                SELECT COLLATION_NAME FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'notifications' AND COLUMN_NAME = 'level';
                """)).isEqualTo("utf8mb4_0900_ai_ci");

        // when and then
        assertThat(assertMysql(legacySchema, copy)).endsWith("1\t1");
        assertThat(assertMysql(legacySchema, copy)).endsWith("0\t0");
        assertMysql(legacySchema, legacyRows(rejectedId));
        assertMysql(DESTINATION_SCHEMA, """
                CREATE TRIGGER reject_notification BEFORE INSERT ON notifications FOR EACH ROW
                SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'notification insert rejected by test';
                """);
        try {
            var failure = runMysql(legacySchema, copy);
            assertThat(failure.exitCode()).isNotZero();
            assertThat(failure.output()).contains("notification insert rejected by test");
            assertThat(assertMysql(DESTINATION_SCHEMA, """
                    SELECT COUNT(*) FROM follows WHERE id = UUID_TO_BIN('%1$s');
                    SELECT COUNT(*) FROM notifications WHERE id = UUID_TO_BIN('%1$s');
                    """.formatted(rejectedId))).isEqualTo("0\n0");
        } finally {
            assertMysql(DESTINATION_SCHEMA, "DROP TRIGGER reject_notification;");
        }
        assertThat(assertMysql(legacySchema, copy)).endsWith("1\t1");
    }

    @Test
    void 팔로우_쌍이_중복되면_대상_DB의_관계를_보존하고_나머지를_이관한다() throws Exception {
        // given
        var legacySchema = "realtime_legacy_" + UUID.randomUUID().toString().replace("-", "");
        var migration = new ClassPathResource(INITIAL_MIGRATION).getContentAsString(StandardCharsets.UTF_8);
        var copy = Files.readString(Path.of("scripts/mysql/migrate-realtime-data.sql"));
        var existingId = UUID.randomUUID();
        var earliestId = UUID.randomUUID();
        var notificationId = UUID.randomUUID();
        var followerId = UUID.randomUUID();
        var existingFolloweeId = UUID.randomUUID();
        var newFolloweeId = UUID.randomUUID();
        assertMysql(DESTINATION_SCHEMA, "CREATE DATABASE " + legacySchema);
        assertMysql(legacySchema, migration);
        assertMysql(DESTINATION_SCHEMA, """
                INSERT INTO follows (id, follower_id, followee_id)
                VALUES (UUID_TO_BIN('%s'), UUID_TO_BIN('%s'), UUID_TO_BIN('%s'));
                """.formatted(existingId, followerId, existingFolloweeId));
        assertMysql(legacySchema, """
                INSERT INTO follows (id, created_at, follower_id, followee_id)
                VALUES (UUID_TO_BIN(UUID()), '2026-12-01', UUID_TO_BIN('%1$s'), UUID_TO_BIN('%2$s')),
                       (UUID_TO_BIN(UUID()), '2026-12-02', UUID_TO_BIN('%1$s'), UUID_TO_BIN('%3$s')),
                       (UUID_TO_BIN('%4$s'), '2026-12-01', UUID_TO_BIN('%1$s'), UUID_TO_BIN('%3$s'));
                INSERT INTO notifications (id, receiver_id, title, content, level)
                VALUES (UUID_TO_BIN('%5$s'), UUID_TO_BIN('%3$s'), '알림', '본문', 'INFO');
                """.formatted(followerId, existingFolloweeId, newFolloweeId, earliestId, notificationId));

        // when
        var result = assertMysql(legacySchema, copy);

        // then
        assertThat(result).endsWith("1\t1");
        assertThat(assertMysql(DESTINATION_SCHEMA, """
                SELECT BIN_TO_UUID(id) FROM follows WHERE follower_id = UUID_TO_BIN('%s');
                """.formatted(followerId)).lines()).containsExactlyInAnyOrder(existingId.toString(), earliestId.toString());
        assertThat(assertMysql(DESTINATION_SCHEMA, """
                SELECT COUNT(*) FROM notifications WHERE id = UUID_TO_BIN('%s');
                """.formatted(notificationId))).isEqualTo("1");
        assertThat(assertMysql(legacySchema, copy)).endsWith("0\t0");
    }

    @Test
    void 기존_필수_ID가_누락되면_스키마와_데이터를_보존하고_보정_후_제약을_추가한다() throws Exception {
        // given
        var legacySchema = "realtime_upgrade_" + UUID.randomUUID().toString().replace("-", "");
        var initialMigration = new ClassPathResource(INITIAL_MIGRATION).getContentAsString(StandardCharsets.UTF_8);
        var requiredIdsMigration = new ClassPathResource(REQUIRED_USER_IDS_MIGRATION).getContentAsString(StandardCharsets.UTF_8);
        assertMysql(DESTINATION_SCHEMA, "CREATE DATABASE " + legacySchema);
        assertMysql(legacySchema, initialMigration);
        assertMysql(legacySchema, """
                INSERT INTO follows (id, follower_id, followee_id)
                VALUES (UUID_TO_BIN(UUID()), UUID_TO_BIN(UUID()), UUID_TO_BIN(UUID()));
                INSERT INTO notifications (id) VALUES (UUID_TO_BIN(UUID()));
                """);

        // when
        var failure = runMysql(legacySchema, "SET SESSION sql_mode = '';\n" + requiredIdsMigration);

        // then
        assertThat(failure.exitCode()).isNotZero();
        assertThat(failure.output()).contains("realtime_user_ids_must_be_present");
        var nullableColumnsQuery = """
                SELECT COUNT(*) FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE() AND IS_NULLABLE = 'YES'
                    AND ((TABLE_NAME = 'follows' AND COLUMN_NAME IN ('follower_id', 'followee_id'))
                    OR (TABLE_NAME = 'notifications' AND COLUMN_NAME = 'receiver_id'));
                """;
        assertThat(assertMysql(legacySchema, nullableColumnsQuery)).isEqualTo("3");
        assertThat(assertMysql(legacySchema, "SELECT COUNT(*) FROM notifications WHERE receiver_id IS NULL;"))
                .isEqualTo("1");

        assertMysql(legacySchema, "UPDATE notifications SET receiver_id = UUID_TO_BIN(UUID());");
        assertMysql(legacySchema, requiredIdsMigration);
        assertThat(assertMysql(legacySchema, nullableColumnsQuery)).isEqualTo("0");
        assertThat(assertMysql(legacySchema, "SELECT COUNT(*) FROM notifications WHERE receiver_id IS NOT NULL;"))
                .isEqualTo("1");
    }

    @Test
    void 기존_알림의_누락값을_보정하면_Flyway_이력_복구_없이_재시작한다() throws Exception {
        // given
        var legacySchema = "realtimeupgrade" + UUID.randomUUID().toString().replace("-", "");
        var catalog = "--spring.datasource.hikari.catalog=" + legacySchema;
        assertMysql(DESTINATION_SCHEMA, "CREATE DATABASE " + legacySchema);
        assertMysql(DESTINATION_SCHEMA, "GRANT ALL ON `" + legacySchema + "`.* TO 'mopl_realtime'@'%';");
        try (var previous = startApplication(catalog, "--spring.flyway.target=202612221500")) {
            assertThat(previous.getBean(JdbcTemplate.class).queryForObject("SELECT DATABASE()", String.class))
                    .isEqualTo(legacySchema);
        }
        assertMysql(legacySchema, """
                INSERT INTO notifications (id, receiver_id, content, level)
                VALUES (UUID_TO_BIN(UUID()), UUID_TO_BIN(UUID()), '기존 본문', 'WARNING');
                """);

        // when and then
        assertThatThrownBy(() -> startApplication(catalog).close())
                .hasRootCauseMessage("Fill in NULL title, content, or level values in notifications before restarting.");
        var migrationHistoryQuery = "SELECT success FROM flyway_schema_history WHERE version = '202612281200';";
        assertThat(assertMysql(legacySchema, migrationHistoryQuery)).isEmpty();
        var nullableColumnsQuery = """
                SELECT COUNT(*) FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'notifications'
                  AND COLUMN_NAME IN ('title', 'content', 'level') AND IS_NULLABLE = 'YES';
                """;
        assertThat(assertMysql(legacySchema, nullableColumnsQuery)).isEqualTo("3");
        assertThat(assertMysql(legacySchema, "SELECT title, content, level FROM notifications;"))
                .isEqualTo("NULL\t기존 본문\tWARNING");

        assertMysql(legacySchema, "UPDATE notifications SET title = '보정된 제목';");
        try (var restarted = startApplication(catalog)) {
            assertThat(restarted.isActive()).isTrue();
        }
        assertThat(assertMysql(legacySchema, migrationHistoryQuery)).isEqualTo("1");
        assertThat(assertMysql(legacySchema, nullableColumnsQuery)).isEqualTo("0");
        assertThat(assertMysql(legacySchema, "SELECT title, content, level FROM notifications;"))
                .isEqualTo("보정된 제목\t기존 본문\tWARNING");
    }

    private ConfigurableApplicationContext startApplication(String... overrides) {
        var arguments = new ArrayList<>(List.of("--spring.profiles.active=mysql-integration", "--" + DATASOURCE_URL,
                "--" + DATASOURCE_USERNAME, "--" + DATASOURCE_PASSWORD, "--" + DATASOURCE_DRIVER,
                "--" + FLYWAY_ENABLED, "--" + HIBERNATE_VALIDATE));
        arguments.addAll(List.of(overrides));
        return new SpringApplicationBuilder(RealtimeServiceApplication.class)
                .web(WebApplicationType.NONE)
                .run(arguments.toArray(String[]::new));
    }

    private String legacyRows(UUID id) {
        return """
                INSERT INTO follows (id, created_at, follower_id, followee_id)
                VALUES (UUID_TO_BIN('%1$s'), '2026-12-11 17:30:00.123456', UUID_TO_BIN(UUID()), UUID_TO_BIN(UUID()));
                INSERT INTO notifications (id, created_at, receiver_id, title, content, level)
                VALUES (UUID_TO_BIN('%1$s'), '2026-12-11 17:30:00.123456', UUID_TO_BIN(UUID()), '알림', '본문', 'INFO');
                """.formatted(id);
    }

    private String assertMysql(String database, String sql) throws IOException, InterruptedException {
        var result = runMysql(database, sql);
        assertThat(result.exitCode()).as(result.output()).isZero();
        return result.output();
    }

    private MysqlResult runMysql(String database, String sql) throws IOException, InterruptedException {
        var container = Objects.requireNonNull(System.getenv("MOPL_MYSQL_TEST_CONTAINER"));
        var builder = new ProcessBuilder(List.of("docker", "exec", "-i", "-e", "MYSQL_PWD", container,
                "mysql", "--protocol=socket", "--user=root", "--batch", "--skip-column-names",
                "--default-character-set=utf8mb4", "--database=" + database)).redirectErrorStream(true);
        builder.environment().put("MYSQL_PWD", Objects.requireNonNull(System.getenv("MOPL_MYSQL_TEST_ROOT_PASSWORD")));
        Process process = builder.start();
        try (var input = process.getOutputStream()) {
            input.write(sql.getBytes(StandardCharsets.UTF_8));
        }
        if (!process.waitFor(MYSQL_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new IllegalStateException("The MySQL test command timed out");
        }
        try (var output = process.getInputStream()) {
            return new MysqlResult(process.exitValue(), new String(output.readAllBytes(), StandardCharsets.UTF_8).strip());
        }
    }

    @Test
    void 기존_팔로우_중복을_정리한_뒤_재시작하면_새로운_중복_등록을_거절한다() throws Exception {
        // given
        var legacySchema = "realtimefollow" + UUID.randomUUID().toString().replace("-", "");
        var catalog = "--spring.datasource.hikari.catalog=" + legacySchema;
        var followerId = UUID.randomUUID();
        var followeeId = UUID.randomUUID();
        var duplicateId = UUID.randomUUID();
        var accessToken = "test-access-token";
        var userServiceClient = mock(UserServiceClient.class);
        given(userServiceClient.exists(followeeId, accessToken)).willReturn(true);
        assertMysql(DESTINATION_SCHEMA, "CREATE DATABASE " + legacySchema);
        assertMysql(DESTINATION_SCHEMA, "GRANT ALL ON `" + legacySchema + "`.* TO 'mopl_realtime'@'%';");
        try (var previous = startApplication(catalog, "--spring.flyway.target=202612281200")) {
            assertThat(previous.isActive()).isTrue();
        }
        assertMysql(legacySchema, """
                INSERT INTO follows (id, follower_id, followee_id)
                VALUES (UUID_TO_BIN(UUID()), UUID_TO_BIN('%1$s'), UUID_TO_BIN('%2$s')),
                       (UUID_TO_BIN('%3$s'), UUID_TO_BIN('%1$s'), UUID_TO_BIN('%2$s'));
                """.formatted(followerId, followeeId, duplicateId));

        // when and then
        assertThatThrownBy(() -> startApplication(catalog).close())
                .hasRootCauseMessage("follows 테이블의 중복 팔로우 관계를 정리한 뒤 서비스를 다시 시작하세요.");
        assertThat(assertMysql(legacySchema, "SELECT COUNT(*) FROM follows;")).isEqualTo("2");
        assertMysql(legacySchema, "DELETE FROM follows WHERE id = UUID_TO_BIN('%s');".formatted(duplicateId));
        try (var restarted = startApplication(catalog)) {
            var followService = new FollowService(restarted.getBean(FollowRepository.class), userServiceClient);
            assertThatThrownBy(() -> followService.register(followerId, followeeId, accessToken))
                    .isInstanceOfSatisfying(FollowRegistrationException.class,
                            exception -> assertThat(exception.getCode()).isEqualTo("DUPLICATE_FOLLOW"));
        }
        assertThat(assertMysql(legacySchema, "SELECT COUNT(*) FROM follows;")).isEqualTo("1");
    }

    private record MysqlResult(int exitCode, String output) {}
}
