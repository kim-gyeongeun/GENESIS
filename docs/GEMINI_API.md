# Gemini API 연결 안내

1. https://aistudio.google.com/apikey 에서 Google 계정으로 로그인합니다.
2. 기존 API 키가 있으면 사용하거나 Create API key( API 키 만들기 )를 선택해 프로젝트를 지정하고 키를 복사합니다.
3. Android Studio에서 GENESIS를 실행한 뒤 오른쪽 상단 설정(톱니바퀴)을 엽니다.
4. Gemini API 키 입력란에 키를 붙여넣습니다. 생성 모델 ID 기본값은 `gemini-3.8-flash`, 임베딩 모델 ID 기본값은 `gemini-embedding-001`입니다. 계정에서 지원하는 모델인지 확인하세요.
5. 설정 저장을 누르고 설정을 다시 열어 연결 확인을 누릅니다. 대화 모델과 임베딩 모델의 결과를 각각 확인합니다.
6. AI 비서 메뉴에서 간단한 질문을 보내고, 기억 검색·스마트 스캔·GEN LAB 등 필요한 기능을 테스트합니다.

## 오류 해결

- 400: 키 또는 요청·모델 설정 확인.
- 401/403: 키 유효성 및 프로젝트 접근 권한 확인.
- 404: 사용 가능한 모델 ID 확인. 공식 모델 목록: https://ai.google.dev/gemini-api/docs/models
- 429: 사용량 제한 확인. AI Studio에서 프로젝트의 한도 및 결제 상태 확인. 무료 제공 여부는 모델별·계정별로 다릅니다.

API 키를 소스 코드, GitHub, PPT, 영상, 메신저에 노출하지 마세요. Android 앱 내 설정에서만 입력합니다. 브라우저 미리보기는 키를 새로고침 전까지만 유지합니다. Android Keystore와 Gemini 실제 연결은 기기에서 검증해야 합니다. 별도 Python 서버는 필요하지 않습니다.
