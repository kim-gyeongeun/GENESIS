# GitHub 제출 안내

2024145044 김경은 · GENESIS · 딥러닝 수업

## 1. GitHub Desktop에서 저장소 만들기

1. 최종 ZIP을 압축 해제합니다. `GENESIS` 폴더에 `README.md`, `settings.gradle`, `app/` 등이 있는지 확인합니다.
2. GitHub Desktop에서 File → Add Local Repository를 선택하고 압축 해제한 `GENESIS` 폴더를 지정합니다. Git 저장소가 아니라고 나오면 Create a repository를 선택하여 **이 폴더 자체**에 저장소를 초기화합니다. 다른 폴더를 중첩 생성하지 않습니다.
3. 실행 영상을 넣으려면 `docs/demo.mp4`로 저장하고 README의 영상 항목을 `[실행 영상](docs/demo.mp4)`로 수정합니다. 100 MiB 이상이면 GitHub 일반 파일 업로드가 제한되므로 압축하거나 외부 영상 링크를 사용합니다. PPT에 영상을 삽입한 경우 `docs/presentation/`의 PPT도 교체합니다. 변경 목록을 확인합니다. `README.md`, `app/`, `ml/`, `docs/`, `tests/`, Gradle 파일과 `.gitignore` 등이 포함되어 있어야 합니다. API 키, `local.properties`, 빌드 산출물, 개인 기록 및 백업 파일은 올리지 않습니다.
4. Summary에 `GENESIS final submission`을 입력하고 Commit을 누릅니다. 초기 커밋이 자동 생성된 경우 이 단계는 건너뜁니다.
5. Publish repository를 누르고 저장소 이름을 `GENESIS`으로 입력합니다. 교수님이 저장소를 볼 수 있도록 수업에서 요구한 공개 범위나 초대 권한을 설정합니다. 개인정보가 담긴 발표자료가 포함되어 있으므로 공개 여부를 직접 결정합니다.
6. GitHub 웹에서 README, 소스와 발표자료가 정상적으로 표시되는지 확인합니다. 저장소 주소(예: `https://github.com/본인아이디/GENESIS`)를 복사해 e-class에 제출합니다. 비공개 저장소라면 교수님이 접근할 수 있는지 확인합니다.

## 2. Android Studio 실행

- 압축 해제한 GENESIS 폴더를 Android Studio에서 엽니다. SDK 34 및 Gradle JDK 17을 준비합니다.
- 최초 wrapper JAR는 포함되지 않아 인터넷으로 받습니다. Windows PowerShell: `./gradlew.bat --version` / macOS: `chmod +x gradlew && ./gradlew --version`.
- Gradle Sync 후 실제 Android 8.0 이상 기기 또는 에뮬레이터에서 Run을 실행합니다.
- 앱 설정에 본인 Gemini API 키를 입력합니다. 키를 소스에 직접 쓰지 않습니다.
- `DEVICE_CHECKLIST.md`에 따라 검증 후 제출하세요. APK는 이 ZIP에 포함되지 않습니다.

## 3. 검증 범위

기존 소스의 표시용 앱 이름만 GENESIS로 정리했습니다. 내부 버전 번호와 기능 코드는 유지했습니다. 제출용 README, 문서 및 발표자료를 추가했습니다. 기존 테스트 보고서를 그대로 보존했습니다. 패키징 시 시도한 브라우저 학습 테스트는 제한 시간 내 종료되지 않아 새로운 통과 결과로 간주하지 않습니다. 실제 Android 빌드 및 Gemini API 연동은 미검증입니다. GitHub 저장소 생성이나 업로드는 수행하지 않았습니다.
