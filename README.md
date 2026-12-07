# 모두의 플리

[![Coverage](https://codecov.io/gh/jeje-yiya/mopl-msa/branch/main/graph/badge.svg)](https://codecov.io/gh/jeje-yiya/mopl-msa)

## 로컬 실행

현재 Gradle 프로젝트에는 루트 Spring Boot 앱 하나가 있습니다. JDK 17과 Docker Compose v2를 사용합니다.

1. `cp -n .env.example .env`를 실행하고 개인용 MySQL 사용자 및 root 비밀번호를 입력합니다.
2. `docker compose config --quiet`로 환경변수를 확인합니다.
3. `docker compose up -d --build`로 앱과 MySQL을 시작합니다.
4. `docker compose ps -a`와 `docker compose logs app`으로 기동 상태를 확인합니다.
5. `docker compose down`으로 종료합니다. MySQL 데이터는 명명된 볼륨에 보관됩니다.

앱의 기본 주소는 `http://localhost:8080`입니다. Mac의 DB 클라이언트는 `localhost:3307`, 앱 컨테이너는 `mysql:3306`으로 연결합니다. 비밀번호와 DB명은 MySQL 볼륨을 처음 초기화할 때 적용됩니다.

## 테스트와 CI

`./gradlew clean check bootJar`로 테스트, JaCoCo 줄 커버리지 80% 검사, 실행 JAR 생성을 수행합니다. 테스트는 H2를 사용합니다. MySQL 마이그레이션과 쿼리는 Compose 환경에서도 확인합니다.

- 실행 JAR 경로는 `build/libs/mopl.jar`입니다.
- CI에서 Codecov에 업로드할 파일은 `build/reports/jacoco/test/jacocoTestReport.xml`입니다.
- 로컬 HTML 보고서는 `build/reports/jacoco/test/html/index.html`에서 열 수 있습니다.
- README 배지는 CI가 main 커밋의 보고서를 업로드한 뒤 갱신됩니다.

## 프런트엔드와 API 경로

공식 정적 배포본 1.0.5를 Spring Boot의 `static/`에 포함합니다. 로컬 로그인 화면은 `http://localhost:8080/#/sign-in`이며, 번들은 같은 호스트의 `/api/...`를 호출합니다. 현재 저장소는 초기 앱이며 도메인 API 구현은 별도로 필요합니다.
