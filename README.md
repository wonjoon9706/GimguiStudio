# POTQUEST / PleosAudioGuide

현대자동차 Pleos 공모전용 차량 오디오 학습 앱. 목적지 기반 추천과 일반 콘텐츠 청취를 독립적으로 제공한다.

## 시작하기
1. Git 저장소를 Clone한 후 Android Studio에서 프로젝트 루트를 연다.
2. 필요한 Android SDK를 설치하고 Gradle Sync를 실행한다. SDK 경로는 각 PC의 local.properties에 설정하며 공유하지 않는다.
3. 빌드 설정: minSdk 28, compileSdk/targetSdk 37, AGP 9.5.1, Gradle 9.6.0. Gradle JDK는 Android Studio에서 프로젝트 요구 버전에 맞게 설정한다(Java 소스/타깃 11과 Gradle 실행 JDK는 별개).
4. 오디(Odii)는 기존 AWS 서버가 중계한다. 앱을 빌드/실행하는 사람은 Odii·OpenAI 키를 입력할 필요가 없다. 두 키는 운영 서버에만 설정한다.
5. 개발/테스트 환경: Pleos Connect v2.1.0, Android34 x86_64, 전체 화면2560×1440px·160dpi, 추가 디스플레이400×600px·120dpi(AVD 설정 확인). 앱 영역은 시스템 분할 화면에 따라 달라진다. Pleos Maven 저장소에 접근할 수 있어야 한다.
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
- 제출용 APK: [GimguiStudio_POTQUEST_release.apk 다운로드](https://github.com/wonjoon9706/GimguiStudio/raw/refs/heads/main/apk/GimguiStudio_POTQUEST_release.apk) ([저장소 내 파일](apk/GimguiStudio_POTQUEST_release.apk)). Pleos Connect v2.1.0 환경에 설치하고 인터넷에 연결한다. 심사위원/테스터는 Node.js, .env, OpenAI 키 또는 별도 로그인을 설정할 필요가 없다.
- 이 APK는 `https://api.potquest.app/quiz`의 AWS Lightsail 퀴즈 서버에 연결한다. 개발자 PC·Android Studio·SSH 창은 꺼도 되며, 운영자가 AWS 인스턴스와 퀴즈 컨테이너를 심사 기간 동안 유지해야 한다.
- 종료 안내 → '퀴즈 물약 완성하기' → 문제 준비 → 가볍게/충분히/깊게 선택 → 풀이/해설/결과 순서. 확보한 문제가 적으면 가능한 분량만 활성화한다. P·정지·UX 제한 해제 상태에서만 퀴즈를 허용한다.
- 운행별 청취·콘텐츠별 이어듣기·퀴즈 풀이·보관함은 기기 내부 Room에 저장한다. 누적80% 청취 완료와 해당 운행의 최초 완료 귀속이 출제 대상 판단에 사용된다. seek로 건너뛴 구간은 청취로 세지 않는다.
- QA는 아직 완료하지 않은 대본 포함 오디오로 진행한다. 기존 포션에 귀속된 오디오를 다시 들으면 종료 화면에서 완료0개로 보일 수 있는 알려진 문제가 있다.
- 2026-11-15 공개 모드 AWS 배포 완료. 외부 HTTPS에서 키/토큰 없이 실제 Odii20건·썸네일200·OpenAI 한글1문제/대본 근거 검증 성공. 잘못된 연속 요청은429 차단, 컨테이너 재시작 후 사용량 파일 불변 확인. 서버 테스트15개·앱 단위37개·Release 빌드/서명·APK 키 비포함 검사 및 별도 Pleos 설치/실행 통과. 실제 운행부터 전체 풀이/결과까지의 공개 모드 UI 회귀는 추가 검증 대상이다.
- 제출 APK는 전용 키로 서명한 Release 빌드이며 `apk/` 폴더에 소스와 함께 제공한다. 기존 `POTQUEST-cloud-demo.apk`는 별도 Debug 시연 파일이다. 두 파일은 서명키가 달라 덮어 설치할 수 없다. 기존 기록을 보관하려면 별도 테스트 AVD에 Release를 설치한다. 앱 삭제 시 Room 기록이 삭제된다.
- 제출 페이지에는 이 저장소 주소와 위 APK 다운로드 링크를 입력한다. 이 파일 준비는 제공된 GitHub/APK 업로드 안내에 따른 것이며, 전체 공모전 심사 기준 충족을 보증하지 않는다.

## 개발자가 직접 빌드할 때
- `local.properties`에는 기존 `sdk.dir`을 유지하고 `QUIZ_API_URL=https://api.potquest.app/quiz`를 설정한다. 기본 로컬 개발 주소는 `http://10.0.2.2:8787/quiz`다.
- Odii는 `https://api.potquest.app/odii`를 사용한다. 앱은 ODII_SERVICE_KEY를 읽거나 APK에 포함하지 않으며, 공통 QUIZ_ACCESS_TOKEN도 포함하지 않는다.
- 키를 서버로 옮기는 작업은 앱과 서버를 함께 배포해야 한다. 이전 Debug APK는 공개 서버에서 동작이 달라질 수 있으므로 새 버전으로 검증한다.

## 로컬 퀴즈 서버 개발
- 서버를 로컬에서 개발할 때만 Node.js22 이상을 설치하고 `quiz-server/.env.example`을 같은 폴더의 `.env`로 복사한다.
- 서버 `.env`에 OPENAI_API_KEY와 ODII_SERVICE_KEY를 설정한다. 키는 앱·Git에 넣지 않는다. 공개 모드는 영구 사용량 파일과 서버 측 제한이 필수다.
- `quiz-server` 폴더에서 `npm start` 실행 후 `http://127.0.0.1:8787/health`를 확인한다. ready=true는 키 값의 존재이며 실제 유효성은 생성 요청으로 확인한다.
- 컨테이너의 서버 환경 변수 변경은 단순 docker restart로 반영되지 않는다. 환경 파일을 다시 읽도록 컨테이너를 재생성해야 한다. AWS 설정·요청 제한·키 관리 상세는 [서버 안내](quiz-server/README.md)를 참고한다.
- 공개 모드는 동시 생성1건, IP당 시간당5회, 서버 전체 UTC 일일30회·누적100회로 제한한다. 실패도 포함하고 호스트 사용량 파일로 재시작 시 보존한다. 초기 배포 시 이전 사용을 감안해 누적20회부터 시작한다. 금액 단위 결제 한도나 완전한 남용 방지는 아니며, AWS 운영비·OpenAI 사용료는 별개다.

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

## 1.0.1 물약 이미지 수정
- Release 최적화로 누락되던 물약19종을 명시적으로 보존한다. 기존 기본 병으로 저장된 항목은 이미지 정보만 복구하고 청취·퀴즈 결과를 유지한다.
- 기존 Release 사용자에게는 같은 서명으로 덮어 설치하는 업데이트다. 앱을 삭제하거나 데이터를 지울 필요가 없다. 최적화된 실제 APK의 이미지19종 로딩/저장 복구·보존 검사4개와 사용자 보관함 표시를 확인했다.

## Release 물약 회귀 검사
- `PotionArtwork`에 등록한19종을 명시적으로 참조한다. 새 이미지는 drawable 파일과 맵을 함께 추가한다.
- 서명 설정 후 `./gradlew.bat :app:assembleRelease :app:assembleReleaseAndroidTest -PandroidTestBuildType=release`로 최적화된 앱과 같은 서명의 테스트 APK를 만든다. 기본 테스트 변형은 debug를 유지한다.
- 사용자 기록이 있는 기기에서는 Gradle connected 테스트의 제거/정리 대신 두 APK를 adb install -r로 설치하고, `PotionArtworkReleaseTest`와 `LibraryStoreTest`를 am instrument로 직접 실행한다. 테스트는 별도 임시 DB만 사용한다.
- 배포 APK에서19종 존재·실제 디코딩, 기존 placeholder 복구와 청취/퀴즈 보존·재실행 후 이미지 고정을 검사한다. 보관함 실제 표시도 기기에서 확인한 뒤 APK를 교체한다.

## Release 빌드와 서명키 보관
- `keystore.properties`에 `storeFile`, `storePassword`, `keyAlias`, `keyPassword`를 설정하면 `:app:assembleRelease`에서 해당 키로 서명한다. 설정이 없으면 서명 없는 Release가 생성되므로 그대로 제출하지 않는다.
- 이 PC의 `potquest-release.jks`와 `keystore.properties`는 Git에서 제외한다. 두 파일은 별도 안전한 장소에 백업하고, 이후 배포도 같은 서명키를 사용한다.

## 공유 제외
local.properties, 일반 빌드 산출물, IDE 개인 설정, 비밀키·서명 파일·토큰 원문은 커밋하지 않는다. 공모전 배포용으로 검증한 `apk/GimguiStudio_POTQUEST_release.apk`만 예외로 공유한다. 새 APK에는 Odii·OpenAI 키와 공통 퀴즈 토큰을 포함하지 않는다. 서버 환경 파일과 앱 서명 비밀키도 포함하지 않는다.
Gradle Wrapper, 앱 소스·리소스·테스트, Gradle 설정, AGENTS.md와 docs는 공유한다.

## 현재 제한
퀘스트 보상은 미구현이다. 보관함은 4칸×3줄 선반·포션/오디오/저장 퀴즈 상세 조회를 지원하며, 보관함에서 과거/자유 청취 퀴즈 생성·이어풀기는 미구현이다. MY POT에는 최근 운행 퀴즈 재진입이 있다. 실제 음원은 콘텐츠별 이어듣기를 지원하며, 시연 TTS는 중지 후 처음부터 다시 듣는다. LLM 출제 정확성/실제 차량 시나리오는 추가 검증이 필요하다.
남은 시간 원본값은 수신하지만 단위 검증과 시간 기반 추천 정렬은 미완료다.
자세한 완료/검증/다음 작업은 docs/PROGRESS.md를 참고한다.

## 팀 저장소
https://github.com/wonjoon9706/GimguiStudio

Clone 주소: https://github.com/wonjoon9706/GimguiStudio.git
공유 기준 브랜치: main. 팀원은 저장소 접근 권한을 받은 뒤 Clone하고 기능 브랜치에서 작업한다.
