# POTQUEST / PleosAudioGuide

현대자동차 Pleos 공모전용 차량 오디오 학습 앱. 목적지 기반 추천과 일반 콘텐츠 청취를 독립적으로 제공한다.

## 시작하기
1. Git 저장소를 Clone한 후 Android Studio에서 프로젝트 루트를 연다.
2. 필요한 Android SDK를 설치하고 Gradle Sync를 실행한다. SDK 경로는 각 PC의 local.properties에 설정하며 공유하지 않는다.
3. 빌드 설정: minSdk 28, compileSdk/targetSdk 37, AGP 9.5.1, Gradle 9.6.0. Gradle JDK는 Android Studio에서 프로젝트 요구 버전에 맞게 설정한다(Java 소스/타깃 11과 Gradle 실행 JDK는 별개).
4. 오디(Odii) 음원 연동: 공공데이터포털에서 '한국관광공사_관광지 오디오 가이드정보_GW'를 활용신청하고, 일반 인증키(Decoding)를 각자 local.properties에 `ODII_SERVICE_KEY=발급키`로 추가한다. 키는 커밋하지 않는다. 키가 없어도 빌드되며 홈에 '인증키 미설정'이 표시된다.
5. 실제 내비·음성 검증은 Pleos Connect v2.1.0 에뮬레이터에서 수행한다. Pleos Maven 저장소에 접근할 수 있어야 한다.
6. 실행 구성을 app으로, 실행 장치를 Pleos 에뮬레이터로 선택하고 Run한다. 설치 후 기기 앱 목록에서 POTQUEST를 선택한다.
7. Git push/pull만으로 기기에 앱이 설치되지는 않는다. 최신 main을 받은 뒤 Run 또는 아래 명령으로 설치한다.

```powershell
.\gradlew.bat :app:installDebug
```

기기 테스트가 끝난 뒤 앱이 제거됐으면 다시 Run/installDebug로 설치한다. Gradle 기기 테스트의 정리 과정에서 앱이 제거된 사례가 있으므로 보관할 사용자 기록이 있는 기기에서는 별도 테스트 AVD를 권장한다. 앱 삭제/데이터 초기화 시 Room 기록이 삭제되며 자동 복원은 보장하지 않는다.

Windows 빌드/테스트:
```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
# 에뮬레이터가 연결된 경우
.\gradlew.bat :app:connectedDebugAndroidTest
```

## 심사용 APK와 퀴즈 사용
- 클라우드 연결 시연용 APK: `POTQUEST-cloud-demo.apk`. 전달받은 APK를 Pleos Connect v2.1.0 환경에 설치하고 인터넷에 연결한다. 심사위원/테스터는 Node.js, .env, OpenAI 키 또는 별도 로그인을 설정할 필요가 없다.
- 이 APK는 `https://api.potquest.app/quiz`의 AWS Lightsail 퀴즈 서버에 연결한다. 개발자 PC·Android Studio·SSH 창은 꺼도 되며, 운영자가 AWS 인스턴스와 퀴즈 컨테이너를 심사 기간 동안 유지해야 한다.
- 종료 안내 → '퀴즈 물약 완성하기' → 문제 준비 → 가볍게/충분히/깊게 선택 → 풀이/해설/결과 순서. 확보한 문제가 적으면 가능한 분량만 활성화한다. P·정지·UX 제한 해제 상태에서만 퀴즈를 허용한다.
- 운행별 청취·콘텐츠별 이어듣기·퀴즈 풀이·보관함은 기기 내부 Room에 저장한다. 누적80% 청취 완료와 해당 운행의 최초 완료 귀속이 출제 대상 판단에 사용된다. seek로 건너뛴 구간은 청취로 세지 않는다.
- QA는 아직 완료하지 않은 대본 포함 오디오로 진행한다. 기존 포션에 귀속된 오디오를 다시 들으면 종료 화면에서 완료0개로 보일 수 있는 알려진 문제가 있다.
- 2026-11-15 직접 검증: 외부 HTTPS health200·무토큰 퀴즈401, Pleos의 실제 QuizApi→AWS→OpenAI 한글1문제 생성·대본 근거 검증 성공. 실제 운행부터 전체 풀이/결과까지의 클라우드 UI 회귀·출제 품질 검증은 별도다.
- 현재 파일은 Debug 시연용 서명 APK다. 공모전 공식 제출 규격과 Release 서명 요구는 별도 확인한다. APK 파일은 Git에 포함되지 않는다.

## 개발자가 직접 빌드할 때
- Git pull만으로 시연용 주소/토큰이 설정되지는 않는다. 기본 소스 주소는 로컬 개발용 `http://10.0.2.2:8787/quiz`다.
- 프로젝트 루트 `local.properties`는 `app/`, `quiz-server/`와 같은 위치의 PC별 설정 파일이다. 기존 `sdk.dir`과 `ODII_SERVICE_KEY`는 유지한다.
- 클라우드 퀴즈를 사용하려면 `QUIZ_API_URL=https://api.potquest.app/quiz`와 운영자에게 별도로 전달받은 `QUIZ_ACCESS_TOKEN`을 설정하고 Sync/Run 또는 APK 재빌드를 한다. 실제 토큰은 Git/채팅/스크린샷에 공개하지 않는다.
- OpenAI 키는 APK에 넣지 않고 AWS 서버에만 둔다. 심사용 공통 토큰은 APK에서 추출될 수 있어 완전한 사용자 인증이 아니다. 토큰 변경 시 APK도 재생성해야 한다.

## 로컬 퀴즈 서버 개발
- 서버를 로컬에서 개발할 때만 Node.js22 이상을 설치하고 `quiz-server/.env.example`을 같은 폴더의 `.env`로 복사한다.
- `.env`의 `OPENAI_API_KEY`에 본인 키를 설정한다. 오디 키와 별개다. 서버/앱의 시연 토큰 사용 여부도 일치시킨다.
- `quiz-server` 폴더에서 `npm start` 실행 후 `http://127.0.0.1:8787/health`를 확인한다. ready=true는 키 값의 존재이며 실제 유효성은 생성 요청으로 확인한다.
- 컨테이너의 서버 환경 변수 변경은 단순 docker restart로 반영되지 않는다. 환경 파일을 다시 읽도록 컨테이너를 재생성해야 한다. AWS 설정·요청 제한·키 관리 상세는 [서버 안내](quiz-server/README.md)를 참고한다.
- 기본 동시 생성1건, 프로세스 시작 후 모델 호출 시도100회 제한(실패 포함). 재시작 시 횟수가 초기화되므로 영구/금액 한도가 아니다. 심사 전 운영 점검이 필요하며 AWS 운영비·OpenAI 사용료는 별개다.

## 협업 흐름
- main은 공유 기준 브랜치로 사용하고 기능별 브랜치에서 작업한다.
- 작업 전 AGENTS.md, docs/PROJECT.md, docs/PROGRESS.md와 관련 코드를 확인한다.
- 최신 main에서 브랜치를 만든다. 기존 미커밋 변경은 먼저 정리한다.
```powershell
git switch main
git pull --ff-only
git switch -c feature/explore
```
- 작은 단위로 수정하고 빌드·테스트 후 해당 파일만 선택해 커밋한다.
```powershell
git add app/src/main/java/com/example/pleosaudioguide/ui/ExploreScreen.kt
git commit -m "Add explore categories"
git push -u origin feature/explore
```
- GitHub에서 main 대상 Pull Request를 만들고 팀원이 확인한 뒤 병합한다. main 직접 push와 강제 push는 피한다.
- 작업 도중 main 변경을 반영할 때는 git fetch origin 후 기능 브랜치에서 git merge origin/main을 사용한다. 충돌은 내용을 확인해 해결하고 다시 빌드한다.
- 기능·설계 변경과 직접 수행한 검증 결과는 관련 docs 문서도 함께 갱신한다.

## 탐색 담당자 작업 범위
- 진입점: app/src/main/java/com/example/pleosaudioguide/ui/ExploreScreen.kt
- ExploreScreen(contents, canPlay, onPlay, modifier) 계약을 유지하고 검색·카테고리·목록 UI를 확장한다.
- 콘텐츠 재생은 onPlay(목록, 선택 인덱스)를 호출한다.
- 전달된 modifier를 화면 루트에 적용한다.
- 공통 하단 메뉴·미니 플레이어·재생 ViewModel·SDK는 새로 만들지 않는다.
- 공통 프레임은 ui/GuideApp.kt, 홈은 ui/HomeScreen.kt. 공통 함수 시그니처나 데이터 모델 변경이 필요하면 담당자끼리 먼저 합의한다.
- 탐색 화면의 기본 목록·재생 연결은 이미 구현돼 있다. 중복 개발하지 않는다.

## 공유 제외
local.properties, 빌드 산출물, IDE 개인 설정, 비밀키·서명 파일·토큰은 커밋하지 않는다.
Gradle Wrapper, 앱 소스·리소스·테스트, Gradle 설정, AGENTS.md와 docs는 공유한다.

## 현재 제한
퀘스트 보상은 미구현이다. 보관함은 4칸×3줄 선반·포션/오디오/저장 퀴즈 상세 조회를 지원하며, 보관함에서 과거/자유 청취 퀴즈 생성·이어풀기는 미구현이다. MY POT에는 최근 운행 퀴즈 재진입이 있다. 실제 음원은 콘텐츠별 이어듣기를 지원하며, 시연 TTS는 중지 후 처음부터 다시 듣는다. LLM 출제 정확성/실제 차량 시나리오는 추가 검증이 필요하다.
남은 시간 원본값은 수신하지만 단위 검증과 시간 기반 추천 정렬은 미완료다.
자세한 완료/검증/다음 작업은 docs/PROGRESS.md를 참고한다.

## 팀 저장소
https://github.com/wonjoon9706/GimguiStudio

Clone 주소: https://github.com/wonjoon9706/GimguiStudio.git
공유 기준 브랜치: main. 팀원은 저장소 접근 권한을 받은 뒤 Clone하고 기능 브랜치에서 작업한다.
