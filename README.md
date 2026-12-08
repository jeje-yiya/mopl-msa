# 모두의 플리

[![Coverage](https://codecov.io/gh/jeje-yiya/mopl-msa/branch/main/graph/badge.svg)](https://codecov.io/gh/jeje-yiya/mopl-msa)

[팀 공통 문서](https://app.notion.com/p/429006c1601e80828843fb4d81bf0f0f) · [프로젝트 요구사항](https://codeit.notion.site/2a16fd228e8d8110a676fb33f5a0c221) · [기준 API 명세](https://project.sb.sprint.learn.codeit.kr/sb/mopl/api/swagger-ui.html)

## 로컬 실행

JDK 17, Gradle Wrapper와 Docker Compose를 사용합니다. 현재 브랜치에서는 루트 Spring Boot 앱을 호스트에서 실행하고 MySQL 8.4를 Compose로 실행합니다. 배포 이미지는 배포 구성이 준비되면 사용합니다.

1. `cp -n .env.example .env`로 개인 로컬 설정을 준비하고 `MOPL_DB_PASSWORD`를 설정합니다. Compose와 Java가 같은 값으로 읽도록 따옴표 없는 임의의 16진수 문자열을 사용할 수 있습니다.
2. `docker compose config --quiet`로 구성을 확인한 뒤 `docker compose up -d --wait --wait-timeout 300 mysql`로 MySQL을 시작합니다.
3. 저장소 루트에서 `./gradlew bootRun`을 실행합니다. IntelliJ 실행 구성도 저장소 루트를 작업 디렉터리로 사용합니다.
4. [서비스](http://localhost:8080/) · [상태](http://localhost:8080/actuator/health) · [Swagger UI](http://localhost:8080/swagger-ui.html)를 확인합니다.
5. 앱을 종료한 뒤 `docker compose down`으로 MySQL을 종료합니다. 명명된 볼륨에 DB 데이터가 남습니다.

기본 개발 프로필은 `dev`이며 Compose와 동일한 `.env`를 읽습니다. MySQL의 호스트 포트는 `127.0.0.1:3307`, 컨테이너 포트는 `3306`입니다. 충돌하면 `.env`의 `MOPL_DB_PORT`를 변경합니다. MySQL은 새 볼륨을 초기화할 때 앱 계정과 무작위 root 비밀번호를 생성합니다. 초기화 과정의 MySQL 로그에는 생성된 root 비밀번호가 포함되므로 공유할 때 제거하세요. 기존 볼륨의 계정 정보는 DB에 저장된 값을 사용합니다.

개발 프로필에서 Redis와 Elasticsearch 상태 검사는 해당 서비스를 함께 사용할 때 `MOPL_REDIS_HEALTH_ENABLED`와 `MOPL_ELASTICSEARCH_HEALTH_ENABLED`로 활성화할 수 있습니다. 운영에서는 `SPRING_PROFILES_ACTIVE=prod`와 `MOPL_DB_HOST`, `MOPL_DB_NAME`, `MOPL_DB_USERNAME`, `MOPL_DB_PASSWORD`를 주입합니다. 운영 DB 기본 포트는 3306이며 Swagger와 OpenAPI HTTP 노출은 꺼집니다. 애플리케이션 로그는 표준 출력에서 수집합니다.

## 테스트와 CI

`./gradlew check bootJar`로 H2 테스트, JaCoCo 줄 커버리지 80% 검사, 실행 JAR 생성을 수행합니다. 테스트는 `test` 프로필을 사용합니다. MySQL 및 Flyway 동작은 개발 DB에서도 확인합니다.

- 실행 JAR은 `build/libs/mopl.jar`입니다.
- JaCoCo HTML 보고서는 `build/reports/jacoco/test/html/index.html`입니다.
- GitHub Actions는 `dev`와 `main` 대상 PR에서 검사를 실행하고, `main` 푸시의 XML 보고서를 Codecov에 업로드합니다. 업로드에는 저장소의 `CODECOV_TOKEN` 설정이 필요합니다.

## 프런트엔드와 API 계약

공식 정적 배포본 1.0.5가 Spring Boot에서 제공됩니다. 로그인 화면 경로는 `/#/sign-in`이고, 번들은 같은 호스트의 `/api/...`를 호출합니다. 로컬 Swagger는 현재 브랜치가 구현한 컨트롤러를 표시합니다. 로그인과 플레이리스트·구독은 담당 도메인 구현 및 인증 연동이 필요합니다.
