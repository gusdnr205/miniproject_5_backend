# miniproject_5_backend

KT AIVLE AI 미니프로젝트 5차 도서관리 백엔드의 개발 시작점입니다. 제공된 `AI_Backend_3일차_실습예시파일/bookapp`을 기반으로 구성했습니다.

## 개발 환경

- Java 17
- Spring Boot 4.2.0
- Gradle Wrapper 9.9.3
- Spring MVC, Spring Data JPA, H2, Lombok, Validation, DevTools

## 실행

IntelliJ에서 저장소 폴더를 Gradle 프로젝트로 열고 Project SDK와 Gradle JVM을 JDK 17로 설정합니다. `BookappApplication`의 main 메서드 또는 Gradle `bootRun`을 실행합니다.

```powershell
./gradlew.bat bootRun
```

Windows에서는 `run-backend.cmd`로도 실행할 수 있습니다. 이 스크립트의 JDK 경로는 `C:\Program Files\Java\jdk-17`입니다. 설치 위치가 다르면 수정하세요.

- API: `http://localhost:8080/books`
- H2 콘솔: `http://localhost:8080/h2-console`
- JDBC URL: `jdbc:h2:mem:bookdb`
- H2 사용자: `sa` / 실습용 비밀번호: `1234`

메모리 DB와 `ddl-auto: create` 설정을 사용하므로 서버 재시작 시 데이터가 초기화됩니다. 시작 시 예제 도서 3권과 회원 5명이 생성됩니다.

## 현재 구성

실습 예제의 도서/회원 Entity, Repository, Service, Controller 및 예외 처리를 포함합니다. React 개발 서버의 localhost 및 127.0.0.1 주소(5173, 3000)를 위한 CORS 설정을 추가했습니다.

| 메서드 | 경로 | 동작 |
| --- | --- | --- |
| GET | `/books` | 목록 조회 |
| GET | `/books/{id}` | 상세 조회 |
| POST | `/books` | 등록 |
| PATCH | `/books/{id}` | 부분 수정 |
| DELETE | `/books/{id}` | 삭제 |

현재 도서 JSON은 실습 예제의 `id`, `title`, `author` 형식을 사용합니다. 요청 예시는 [requests.http](requests.http)에 있습니다.

## 프론트엔드 연동 예정 작업

프론트엔드: [gusdnr205/miniproject_4](https://github.com/gusdnr205/miniproject_4)

- 프론트엔드의 대문자 필드(`ID`, `TITLE`, `AUTHOR_NM` 등)와 매핑
- `AUTHOR_ID`, `CONTENT`, `GENRE`, `COVER_IMAGE_URL`, 작성/수정 시각 추가
- 작성자·장르·등록일 필터와 정렬 지원
- 기존 `/user`, `/genre` 호출에 대한 연동 방식 결정
- AI 표지 Data URL을 위한 TEXT 컬럼 및 PATCH 저장 확장

이 저장소는 실습 예제를 바탕으로 한 준비 단계이며 React 통합과 실제 OpenAI 이미지 생성은 아직 구현하지 않았습니다. API 키나 개인 환경 설정은 커밋하지 마세요.

## 검증

```powershell
./gradlew.bat test bootJar
```

초기 준비 시 빌드와 컨텍스트 테스트를 통과했으며, 실행 중인 서버에서 CRUD, 검증 실패 400, 없는 도서 404, CORS preflight, H2 콘솔 접속을 확인했습니다.
