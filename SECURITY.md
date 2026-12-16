# GENESIS 1.2 — 보안 및 데이터 흐름

## 기기 내부 저장

- Android 생활 기록: AES/GCM/NoPadding으로 암호화 후 SharedPreferences에 ciphertext 저장.
- 생활 기록 암호화 키: Android Keystore에서 생성하며 앱 데이터 암호화에만 사용.
- Gemini API 키: 별도 Android Keystore 키로 암호화하며 생활 데이터 키와 분리.
- v1.1 이전 데이터: v1.2 최초 실행 시 암호화 저장 성공 후 WebView localStorage의 이전 키를 삭제.
- 브라우저 미리보기: Android 브리지가 없으므로 일반 브라우저 localStorage를 사용. 민감한 실제 데이터를 넣지 말 것.

## 백업 파일

- 형식: JSON envelope를 PBKDF2-HMAC-SHA256(310,000 iterations)으로 파생한 256-bit 키와 AES-256-GCM으로 암호화.
- Salt: 16 bytes, nonce: 12 bytes, GCM authentication tag: 128 bits.
- Authenticated additional data: `GENESIS_BACKUP_V1`.
- 백업 파일에는 앱 생활 데이터가 포함되며 Gemini API 키는 포함되지 않음.
- 비밀번호는 앱에 저장하지 않음. 비밀번호 분실 시 백업 복구 불가.
- 복원은 현재 앱 데이터를 교체하므로 사용자 확인을 요구함.

## 네트워크 전송

- Gemini 요청은 HTTPS로 Google Gemini API에 전송.
- API 키는 HTTP 요청 헤더로 네이티브 코드에서 전달하며 웹 페이지 JavaScript에 반환하지 않음.
- AI 기능을 사용할 때 질문, 관련 기억·생활 기록 일부 및 선택 이미지가 외부 AI 서비스로 전송될 수 있음.

## 한계

- 이 버전은 종단간 암호화가 아니며 앱 실행 중 데이터는 메모리에서 평문으로 처리됨.
- 서버 계정, 기기 간 동기화, 자동 클라우드 백업, 원격 삭제, 보안 감사는 제공하지 않음.
- Android Keystore와 Storage Access Framework의 실제 기기 검증이 필요함.


## v1.3 자동 알림

자동 기능은 기본 꺼짐입니다. 백그라운드 서비스는 기존 암호화 상태를 읽으며 기록을 수정하지 않습니다. 중복 방지 이력은 SHA-256 해시 및 발송 시각을 기기 내부 SharedPreferences에 저장하며 32일 이후 정리합니다. 자동 Gemini 사용을 선택한 경우 숫자 집계만 Google로 전송합니다. 기기 알림에 제목이 표시될 수 있으며 잠금 화면 비공개 표시를 요청합니다. Android 사용자 설정과 제조사 정책이 적용됩니다. 실제 OS 환경은 추가 검증이 필요합니다.

## v1.4 캘린더 권한

READ_CALENDAR는 직접 요청한 경우에만 사용합니다. 조회 데이터는 제목, 시작 날짜·시간뿐이며 승인한 복사본만 기존 암호화 데이터에 저장됩니다. 캘린더 조회 자체는 외부 서버에 전송하지 않습니다. 저장한 일정은 기존 AI 요청의 문맥에 포함될 수 있습니다. 내보내기는 외부 캘린더 앱이 저장을 결정하며 WRITE_CALENDAR는 사용하지 않습니다. 권한을 철회해도 이미 가져온 복사본은 GENESIS에 남으므로 필요하면 직접 삭제하세요.
