# POTQUEST API 서버

Node.js22 이상, 외부 npm 의존성 없음. 기존 AWS Lightsail Docker+Caddy에서 퀴즈와 Odii를 함께 중계한다. OpenAI·Odii 키는 서버 .env에만 보관하고 공개 APK에는 넣지 않는다.

## 공개 배포 설정
- 주소: https://api.potquest.app/quiz, https://api.potquest.app/odii/storyLocationBasedList, https://api.potquest.app/odii/storySearchList.
- PUBLIC_DEMO=true에서는 로그인/공통 APK 토큰 없이 접근한다. APK 속 토큰을 비밀 인증으로 취급하지 않는다.
- 2026-11-15 기존 AWS 서버 공개 모드 배포 완료. /health의 protection=durable-limits-v1, odiiReady=true, publicDemo=true로 확인한다. 외부 무토큰 Odii20건/썸네일200·실제 한글 퀴즈1문제/근거 검증·연속 요청429 및 컨테이너 재시작 후 사용량 파일 불변을 직접 확인했다.
- 서버 .env: OPENAI_API_KEY, ODII_SERVICE_KEY(Decoding), PUBLIC_DEMO=true, TRUST_PROXY=true, USAGE_FILE=/data/usage.json, MAX_GENERATIONS=100, MAX_DAILY_GENERATIONS=30.
- TRUST_PROXY=true는 Caddy가 외부 입력 X-Forwarded-For를 덮어 쓰고 Docker 포트가 127.0.0.1:8787로만 바인딩된 현재 배포에서만 사용한다. Cloudflare는 DNS only 유지. 8787 외부 개방 금지.
- 호스트 ~/potquest-quiz/data를 /data에 마운트한다. Node UID1000에 쓰기 권한 필요. 실행은 단일 프로세스·단일 컨테이너로 제한한다.
- usage.json이 없거나 손상되면 공개 서버가 시작되지 않는다. 저장 실패 시 유료 호출 전에503으로 차단한다. 파일 삭제·수동 초기화·백업 복원은 상한을 약화하므로 하지 않는다. 데이터 파일도 백업한다.
- SSH 창·개발자 PC는 꺼도 된다. AWS 인스턴스·컨테이너는 심사 기간 동안 운영하며 비용은 별도 발생한다.

## 남용 제한
- 퀴즈: IP당 분당10요청, 시간당 유료 생성 시도5회, 서버 전체 UTC 일일30회, 누적100회. 동시 모델 호출1건. 실패·취소도 생성 횟수에 포함한다.
- 누적/일일/IP별 시간당 시도는 모델 호출 전에 디스크에 기록한다. 정상 컨테이너 재시작으로 초기화되지 않는다. 분당 제한과 Odii 캐시는 메모리에 보관한다.
- 신규 공개 배포는 이전 사용량을 과소평가하지 않도록 누적20회부터 시작한다. 기존 ledger가 있으면 그대로 사용한다. 따라서 첫 배포의 남은 생성 시도는 최대80회다.
- 모델과 max_output_tokens=8000, 입력 최대100,000자, 요청 본문1MiB, 생성90초 제한은 기존과 동일. 횟수 상한은 금액 단위의 결제 한도가 아니다.
- Odii: IP당 분당60요청, 서버 전체 UTC 일일 상위 API 호출800회, 동시 상위 호출1건. 동일 요청은1시간 캐시(최대200개). 캐시 적중은 상위 API 호출량을 소모하지 않는다.
- 허용 Odii 기능은 좌표/반경 조회와 키워드 검색뿐이다. 외부 URL·serviceKey 등 추가 파라미터를 거부한다. 고정 HTTPS 상위 API만 호출하고 리다이렉트를 거부한다. 원본 오류/헤더 대신 정해진 필드만 반환한다.
- 로그인 없는 공개 서비스는 다수 IP의 남용·서비스 거부까지 완전히 차단하지 못한다. 공유 IP의 심사위원도 IP 제한을 함께 사용한다. 상한에 도달하면 운영자 확인이 필요하다.

## 기존 AWS 서버 갱신
이 PC에서 프로젝트 루트 기준:
```powershell
powershell -NoProfile -File quiz-server/deploy.ps1 -KeyPath "다운로드한 Lightsail 키의 전체 경로.pem"
```
- local.properties의 기존 ODII_SERVICE_KEY를 암호화 SSH 표준입력으로 전송한다. 화면/명령 인자/로그에 키를 출력하지 않는다. OpenAI 키는 기존 서버 .env를 유지한다.
- 코드 복사 → 이미지 빌드 → 데이터 폴더 권한 설정 → 기존 컨테이너 정지/백업 이름 변경 → 새 컨테이너 시작 → health 확인 순서다. health 실패 시 이전 컨테이너로 복원한다. 잠깐 서비스 중단이 있다.
- .env와 이전 컨테이너 백업은 서버에 보존한다. 새 이미지에 .env는 넣지 않는다. 환경 변수 변경에는 컨테이너 재생성이 필요하다.
- SSH 기본 키가 없는 경우 Lightsail Connect에서 Download default key로 받은 파일 경로를 지정한다. 키 파일은 Git/채팅에 올리지 않는다.

## 로컬 실행/테스트
.env.example을 .env로 복사해 서버 키를 설정하고 npm start. 로컬 HOST는127.0.0.1, TRUST_PROXY=false, PUBLIC_DEMO=false가 기본이다. 별도 USAGE_FILE이 없으면 개발용 제한은 메모리에 보관된다. 공개 배포에는 이 모드를 쓰지 않는다.
앱 기본 퀴즈 주소는 local.properties의 QUIZ_API_URL을 사용하며, 공개 배포 APK는 https://api.potquest.app/quiz다. Odii는 HTTPS 서버로 연결한다.
npm test는 실제 API 비용 없이 고정 응답으로 입력·근거·제한·영구 카운터·키 비노출을 검증한다. 실제 클라우드 출제·Odii 조회는 배포 후 별도로 확인한다.

POST /quiz 요청: tripId, count(1~10), sources([{id,title,script}]).
응답: tripId, count, questions([{sourceId,prompt,options[3],correctIndex,explanation,evidence}]).
sources는 신뢰하지 않는 참고 대본이며 대본 ID·제목·본문과 문제 수만 모델에 보낸다. 위치/운행 시각은 모델에 보내지 않는다. 원문 근거 검증은 의미적 정답 정확성을 보장하지 않는다.

공식 근거: [Caddy 프록시 헤더](https://caddyserver.com/docs/caddyfile/directives/reverse_proxy), [Node 파일 저장](https://nodejs.org/api/fs.html).
