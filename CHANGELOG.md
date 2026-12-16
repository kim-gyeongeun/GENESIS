# v4.0 — 최종 통합 안정화

- AI 결과 저장 실패 복구, 백업 복원 경쟁 상태 방지, 모델 ID 접두사 정규화, 잘못된 날짜 처리.
- 기존 UI, 모델, 기능 및 데이터 구조 유지. 실제 기기와 API 검증은 미완료.

## 2.0 — Release candidate

- 기존 6개 메뉴, 패키지, 저장소 유지. versionCode 8.
- 생성 및 임베딩 모델 별도 연결 진단, HTTP 오류 안내, 브라우저 요청 시간 제한.
- 설정 저장 실패 및 전체 삭제 실패 롤백, 키 삭제 실패 안내, 미전송 채팅 보존.
- 적응형 앱 아이콘, Android 12 이상 시작 화면 리소스, WebView 네트워크 제한.
- 제출용 README, 딥러닝 설명 및 실기기 체크리스트, 선택적 GitHub Actions 빌드 설정.
- SDK 빌드, 실제 Gemini, 기기 검증 및 CI 실행 미확인.

# v1.6 — UI/UX update

- White-first home, navigation, sheets and empty states.
- Non-blocking first-run guide and chat composer/draft handling.
- Undo most recent record deletion for 8 seconds; rollback on storage failure.
- Remove demo seed menu and implementation; retain test fixture image.
- Keep package, encrypted storage, AI model and native integration code. Android device verification pending.

# GENESIS CHANGELOG

## 1.5 — 2026-12-06

- 일정 소요 시간 입력, 기존 일정 충돌 검사, 수동 저장 시 경고.
- MLP 우선순위 + 기한 + 빈 시간 기반 하루 계획 미리보기 및 선택 추가. 기존 일정 자동 변경 없음.
- AI 제안 선택 승인/거절, 중복/충돌 재검증, 저장 실패 시 롤백.
- 새 필드 백업 복원 유지, 스캔/생활 점검 기억 제안 필터링.
- Chromium 신규 UI 테스트 및 기존 브라우저/JVM 테스트 통과. Android SDK/기기/실제 Gemini 미검증.

## 1.4 — 2026-12-06

- Android Calendar Provider를 이용한 일정 조회 및 선택 가져오기, 7/30/90일 범위, 최대 200개.
- 읽기 권한 요청/거부 처리, 제목·날짜·시작 시간 중복 방지, 저장 실패 롤백.
- ACTION_INSERT를 통한 사용자 확인형 일정 내보내기(종일/시간 지정).
- 기존 패키지 ID, 암호화 저장소, UI, MLP 및 알림 유지. 자동 동기화는 제공하지 않음.
- JVM 시간 변환 테스트와 Chromium 모의 브리지 테스트 및 기존 회귀 테스트 통과. 실제 Android SDK/기기/Gemini 미검증.

## 1.3 — 2026-12-06

- Android JobScheduler 기반 백그라운드 일정/마감 및 일일 브리핑 검사.
- Android 13+ 알림 권한, 테스트 알림, 30/60/120분 전 검사, 중복 방지 이력.
- 명시적 선택 시 Gemini 숫자 집계 기반 자동 조언, 실패 시 로컬 요약.
- 기존 화면, 패키지 ID, 암호화 저장 방식 및 딥러닝 모델 유지.
- 알림 날짜 계산 JVM 테스트 및 Chromium 설정 UI 모의 테스트 추가. 실제 Android 빌드/실기기/라이브 Gemini 미검증.

## 1.2 — 2026-12-03

- Android 생활 기록 저장소를 Android Keystore AES-GCM 암호화 방식으로 변경.
- API 키와 생활 데이터에 별도 Keystore 키를 사용.
- v1.1 WebView localStorage 데이터 자동 이전 및 이전 실패 경고 처리.
- PBKDF2-HMAC-SHA256 + AES-256-GCM 기반 암호화 백업 파일 생성.
- Android Storage Access Framework를 통한 백업 저장 및 복원.
- 백업 비밀번호를 앱에 저장하지 않고 Gemini API 키는 백업에서 제외.
- 복원 데이터의 형식과 주요 필드를 검증하고 복원 후 홈 화면으로 이동.
- Android 최소 지원 버전을 API 26(Android 8.0)으로 변경.
- 브라우저 smoke test에 백업/복원 UI, 저장소 이전 모의 테스트 추가.

## 1.1 — 2026-12-03

- 선택형 장기 기억 제안, 승인형 에이전트 개선, 임베딩 기반 기억 검색 개선.
- Android Keystore AES-GCM 기반 Gemini API 키 저장.
- 브라우저 모의 테스트 추가.

## 1.0

- 6개 화면, 일정·할 일·지출·기억 관리, Gemini 연동 구조 및 MLP 우선순위 모델 추가.

## 3.0
- PARALLEL / TREE / CROSSWORLD / 개인 기록 / 선호 MLP 추가
- 홈 빠른 기록과 AI 비서에서 스마트 스캔 접근 유지
- 신규 데이터 백업 및 복원 정규화
- v2.0 기반 재구현, 옛 소스 직접 병합 아님

## 3.1
- 독립 세계별 GEN 대화, 일정·할 일·지출·목표 CRUD 및 완료 상태.
- 가상 대화 프롬프트에서 현실 및 다른 세계 데이터 제외, 사용자 전송 확인.
- 세계별 저장, 백업 복원 정규화 및 기존 데이터 호환.
- 기존 시나리오 분석에 선택 세계의 생활 기록 추가.
- 기존 MLP, 적응형 학습, 현실 제안 승인 유지. 실기기 및 Gemini 실연결 미검증.

## 3.2
- 선택적 기억·목표·성향 상속, 세계 분기 출처 및 조건 변경 기록.
- 현실과 최대 4개 가상 세계의 조건/집계 비교, 동의 기반 Gemini 비교 분석.
- 복원 정규화 및 저장 실패 롤백 테스트 추가. 기존 앱 식별자 및 데이터 구조 유지.

## 3.3
- 홈 및 세계 상세에 GEN LAB 추가: 기기 내 질문, GEN DREAM, CURIOSITY ENGINE, GEN REFLECTION, GEN INSIGHT.
- 현실과 가상 범위별 분석·질문 답변 저장 및 삭제, 기존 백업 정규화 지원.
- 명시적 Gemini 전송 동의, 응답 형식 및 출처 번호 검증, 데이터 변경·저장 실패 시 결과 저장 방지.
- 실천 후보는 사용자 선택 후 기존 에이전트 승인 대기 목록으로 전달.
- 기존 패키지 ID·저장 키·6개 탭·두 MLP 유지. versionCode 12.

## 3.4
- 적응형 MLP 학습 캐시, BCE 학습 곡선 및 카테고리별 점수 표시
- 분리된 내부 검증 데이터 및 다수 클래스 기준 성능 표시
- 에이전트 화면에서 학습 현황 접근
- 기억 검색 차원/유사도 필터 및 인덱싱 저장 실패 롤백
- 기존 API 모델 ID, 데이터 형식 및 패키지 ID 유지

## 3.5
- 홈 빠른 기록 상단 재배치, 오늘의 수치 및 우선순위 정렬.
- 전역 세계 탐색 버튼, 트리 연결선, 대화 입력창 여러 줄 및 초안 유지.
- 반응형 UI와 가상세계 대화 스타일 개선. 기존 모델/네이티브 저장 구조 유지.
- 기존 UX, 신규 제품 UI, CROSSWORLD, GEN LAB, 적응형 학습 Chromium 테스트 통과. 세계별 생활 기록 전체 회귀는 시간 초과.
