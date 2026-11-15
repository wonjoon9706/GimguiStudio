# 공모전 제출 APK

- 파일: [GimguiStudio_POTQUEST_release.apk](GimguiStudio_POTQUEST_release.apk)
- 대상: Pleos Connect v2.1.0, Android 9(API 28) 이상
- 패키지: `com.example.pleosaudioguide`, 버전 `1.0.2`(3), 전용 키로 서명한 Release
- 1.0.2는 하단 런처 아이콘의 흰 배경·여백을 제거한다. 1.0.1의 물약19종 누락 수정·기본 병 이미지 복구도 포함한다. 기존 Release 위에 덮어 설치하면 청취·퀴즈 기록을 보존한다. 앱 삭제/데이터 초기화는 필요 없다. 하단 바에 이전 아이콘이 남으면 에뮬레이터를 재부팅한다.
- 인터넷 필요. 퀴즈 서버: `https://api.potquest.app/quiz`. 별도 로그인·서버/API 키 설정 없이 사용한다.
- 운행 중 청취 후 P·정지·UX 제한 해제 상태에서 종료 안내의 퀴즈 버튼으로 진행한다. 아직 완료하지 않은 대본 포함 콘텐츠로 시연한다. 기존 완료 콘텐츠의 재청취는 퀴즈 대상에서 제외될 수 있다.
- 기존 Debug 앱과 서명이 달라 덮어 설치할 수 없다. 기록을 보존하려면 별도 테스트 AVD를 사용한다. 앱 삭제/데이터 초기화 시 기기 내부 청취·퀴즈 기록도 삭제된다.
- AWS 서버는 심사 기간 동안 운영한다. 개발자 PC·Android Studio·SSH 창은 켜 둘 필요가 없다.

2026-11-15 공개 모드 서버 배포 및 실제 Odii·퀴즈 API 검증 완료. 상세 검증 범위는 프로젝트 README를 확인한다. Odii·OpenAI 키와 공통 퀴즈 토큰, 서명키·암호는 APK에 포함하지 않는다. 전체 사용법과 검증 범위는 [프로젝트 README](../README.md)를 참고한다.
