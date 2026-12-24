# 모두의 플리

[![Coverage](https://codecov.io/gh/jeje-yiya/mopl-msa/branch/main/graph/badge.svg)](https://codecov.io/gh/jeje-yiya/mopl-msa)

[팀 공통 문서](https://app.notion.com/p/429006c1601e80828843fb4d81bf0f0f) · [프로젝트 요구사항](https://codeit.notion.site/2a16fd228e8d8110a676fb33f5a0c221) · [기준 API 명세](https://project.sb.sprint.learn.codeit.kr/sb/mopl/api/swagger-ui.html)

## 로컬 실행

JDK 17, Gradle Wrapper와 Docker Compose를 사용합니다. 세 Spring Boot 서비스를 호스트에서 실행하고 팀 공통 버전인 MySQL 9.7.4.1을 Compose로 실행합니다. 배포 이미지는 배포 구성이 준비되면 사용합니다.

1. `cp -n .env.example .env`로 개인 로컬 설정을 준비하고 `MOPL_DB_PASSWORD`를 설정합니다. Compose와 Java가 같은 값으로 읽도록 따옴표 없는 임의의 16진수 문자열을 사용할 수 있습니다.
2. `docker compose config --quiet`로 구성을 확인한 뒤 `docker compose up -d --wait --wait-timeout 300 mysql`로 MySQL이 healthy 상태가 될 때까지 기다립니다.
3. 실시간 서비스를 처음 실행할 때는 `.env`에 `REALTIME_DB_PASSWORD`를 설정하고 `bash realtime-service/scripts/mysql/prepare-realtime.sh`를 실행합니다. 스크립트가 묻는 실시간 DB 비밀번호에는 같은 값을, root 비밀번호에는 MySQL 볼륨 초기화 시 생성된 값을 입력합니다. 아래 표에서 작업할 서비스를 선택해 저장소 루트에서 실행합니다. IntelliJ의 각 실행 구성도 작업 디렉터리를 저장소 루트로 지정합니다.
4. 해당 포트의 `/actuator/health`에서 상태를 확인합니다. 예를 들어 콘텐츠 서비스의 기본 주소는 `http://127.0.0.1:8082/actuator/health`입니다.
5. 앱을 종료한 뒤 `docker compose down`으로 MySQL을 종료합니다. `mysql-9-data` 볼륨의 DB 데이터는 남으며, 다시 시작할 때 재사용됩니다. 데이터를 완전히 지우는 `docker compose down -v`는 필요한 경우에만 실행하세요.

| 서비스 | 기본 포트 | 실행 명령 |
| --- | ---: | --- |
| 사용자 | 8081 | `./gradlew :user-service:bootRun` |
| 콘텐츠 | 8082 | `./gradlew :content-service:bootRun` |
| 실시간 | 8083 | `./gradlew :realtime-service:bootRun` |

모듈별 `application.yaml`에 서비스 이름과 포트를 두고 `config/spring/shared`의 공통 설정을 각 JAR에 포함합니다. 개발 시 기본 수신 주소는 `127.0.0.1`입니다. 포트가 충돌하면 `SERVER_PORT=8182 ./gradlew :content-service:bootRun`처럼 해당 프로세스에만 지정합니다. 저장소 공용 `.env`에 `SERVER_PORT`를 넣으면 모든 모듈이 같은 포트를 사용합니다.

기본 개발 프로필은 `dev`이며 Compose와 동일한 `.env`를 읽습니다. MySQL 포트는 호스트의 `127.0.0.1:3307`에서 컨테이너의 `3306`으로 연결하며, 충돌하면 `.env`의 `MOPL_DB_PORT`를 변경합니다. Compose는 `mysql-9-data`라는 새 볼륨을 사용합니다. 새 볼륨을 초기화할 때 앱 계정과 무작위 root 비밀번호가 생성됩니다. 초기화 과정의 MySQL 로그에는 생성된 root 비밀번호가 포함되므로 공유할 때 제거하세요. 기존 볼륨의 계정 정보는 DB에 저장된 값을 사용합니다.

개발 프로필에서 Redis와 Elasticsearch 상태 검사는 해당 서비스를 함께 사용할 때 `MOPL_REDIS_HEALTH_ENABLED`와 `MOPL_ELASTICSEARCH_HEALTH_ENABLED`로 활성화할 수 있습니다. 운영에서는 `SPRING_PROFILES_ACTIVE=prod`와 `MOPL_DB_HOST`, `MOPL_DB_NAME`, `MOPL_DB_USERNAME`, `MOPL_DB_PASSWORD`를 주입합니다. 로컬 MySQL에서 사용자·콘텐츠 서비스는 공용 개발 DB에 연결하고, 실시간 서비스는 준비 스크립트가 생성한 `mopl_realtime`에 연결합니다. 도메인별 Flyway 마이그레이션을 추가하기 전에 각 서비스의 스키마와 이력 테이블 소유권을 확정하세요. 운영 연결 값은 서비스별로 주입할 수 있습니다. 운영 DB 기본 포트는 3306이며 Swagger와 OpenAPI HTTP 노출은 우선 꺼지도록 설정했습니다. 애플리케이션 로그는 표준 출력에서 수집합니다.

기본 로그 레벨은 INFO입니다. 개발에서는 `jejeyiya.mopl`을 DEBUG로 기록하며, SQL 확인이 필요하면 `.env`에 `MOPL_LOG_SQL_LEVEL=DEBUG`를 설정합니다. 운영에서는 애플리케이션을 INFO, Hibernate SQL을 WARN으로 기록합니다. JDBC 바인딩 값은 공통으로 기록을 끕니다.

## 테스트와 CI

`./gradlew check bootJar`로 H2 테스트, 모듈별 JaCoCo 보고서 생성, 실행 JAR 생성을 수행합니다. 테스트는 `test` 프로필을 사용합니다. MySQL 및 Flyway 동작은 개발 DB에서도 확인합니다. 첫 마이그레이션을 추가할 때 MySQL 9.7에서 SQL 적용과 검증을 실행하세요.

- 실행 JAR은 각 서비스의 `build/libs/<서비스명>.jar`입니다.
- JaCoCo는 각 서비스 모듈의 줄 커버리지를 독립적으로 계산합니다. 현재는 세 서비스 모두 약 33%로, 각 모듈의 80% 기준에 미달합니다. 다만 현재 시점에서 기준을 낮춰 수치를 맞추기보다 도메인 코드와 테스트가 늘어날 때까지 검증을 기본 빌드에서 우선 분리했습니다.
- `./gradlew build`와 CI는 컴파일·테스트 실패 시 실패하고, 서비스별 커버리지 보고서는 CI 요약에 표시합니다. 80% 검증을 직접 실행하려면 `./gradlew :content-service:jacocoTestCoverageVerification`처럼 모듈을 지정하거나 `./gradlew build jacocoTestCoverageVerification`을 실행할 수 있습니다. 
- 모듈별 JaCoCo HTML 보고서는 각 서비스의 `build/reports/jacoco/test/html/index.html`입니다.
- `.github/workflows/deploy.yml`은 `dev` 대상 PR에서 `./gradlew build`를 실행하고 서비스별 줄 커버리지를 실행 요약에 표시합니다. 모듈별 XML 보고서는 각 서비스의 `build/reports/jacoco/test/jacocoTestReport.xml`입니다. `codecov.yml`은 Codecov 업로드가 설정될 경우 사용할 서비스별 정보성 상태(80% 목표)를 정의하지만, 현재 워크플로에는 업로드 단계가 없으므로 Codecov 배지와 상태는 이 워크플로에서 갱신되지 않습니다.

## 프런트엔드와 API 계약

공식 정적 리소스는 `content-service/src/main/resources/static`에서 관리하며 콘텐츠 서비스 JAR에 한 번 포함합니다. 브라우저의 로그인 경로는 `/#/sign-in`이며, 번들은 동일 출처의 `/api/...`, SSE와 WebSocket 경로를 사용합니다. MSA를 연결할 때는 프런트와 같은 출처에 해당 경로를 라우팅하고, 인증 설정에서 HTML·정적 자산의 익명 접근 범위를 정의해야 합니다.

기존 첨부 명세의 `localhost:8080`은 프런트가 접속하는 단일 출처의 예시입니다. 현재 브랜치에는 게이트웨이가 없으므로 개별 서비스 포트만으로는 로그인부터 구독까지의 화면 흐름을 실행할 수 없는 상태입니다.

콘텐츠 서비스에 인증 없이 JSON을 요청하면 `/index.html`, `/api/playlists`, `/v3/api-docs`는 현재 401을 반환합니다. 정적 파일을 JAR에 포함하는 것과 브라우저에서 로그인 화면을 익명으로 여는 것은 별도의 검증 항목입니다.

각 서비스에서 Swagger UI의 기본 경로는 `/swagger-ui.html`, OpenAPI JSON은 `/v3/api-docs`입니다. 로컬 OpenAPI는 코드잇 제공 명세와 별개로 현재 앱에 등록된 컨트롤러를 보여줍니다. 로그인과 플레이리스트·구독은 담당 도메인 구현 및 인증 연동 뒤에 응답을 대조합니다.

### 1:1 대화 생성

실시간 서비스의 `POST /api/conversations`는 `mopl_realtime`에 대화와 참여자 UUID를 저장합니다. 상대방의 이름과 프로필 이미지는 `MOPL_USER_SERVICE_BASE_URL`의 `GET /api/users/{userId}`로 조회합니다. 사용자 서비스 주소와 JWT 발급자 주소(`MOPL_JWT_ISSUER_URI`)의 로컬 기본값은 `http://127.0.0.1:8081`입니다. JWT의 `sub`는 사용자 UUID이며, 발급자 메타데이터 대신 공개 키 세트를 직접 지정할 때는 `SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_JWK_SET_URI`를 설정합니다.

요청 본문은 `{"withUserId":"상대 UUID"}`이며 Bearer 토큰과 CSRF 쿠키·헤더가 필요합니다. 새 대화는 `200`, `lastestMessage: null`, `hasUnread: false`를 반환합니다. 자기 자신, 존재하지 않는 상대, 이미 대화가 있는 상대에 대한 생성 요청은 `400`으로 처리합니다.
