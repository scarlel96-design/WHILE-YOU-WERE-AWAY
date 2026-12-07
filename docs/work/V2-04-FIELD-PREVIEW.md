# V2-04 — 실제 게임 화면 촬영 fixture

상태: 구현 후보. 실행 및 이미지 품질 확인 NOT RUN.
목적: 원본 NBT와 실제 클라이언트 렌더러로 최근 콘텐츠를 확인한다. AI 이미지나 개략도는 스크린샷 증거로 쓰지 않는다.

## 준비 조건
- Windows 개발 checkout, Java 21, 기존 NeoForge/Gradle 환경.
- 사용자 지정 우측 보조 DISPLAY1. 기존 monitor agent를 준비한다.
- 일반 Minecraft 프로필을 사용하지 않는다. 자동 CI에서 클라이언트를 실행하지 않는다.
- 기존 tools/build-monitor-agent.ps1은 명시된 로컬 JDK 경로를 사용한다. 경로가 다르면 검토 후 준비한다.
- 호출 시각의 고유 ID를 사용한다. 같은 ID를 재사용하지 않는다.

## 명시적 실행
저장소 루트 PowerShell에서 실행한다. 실제 실행은 사용자 승인 및 해당 환경에서만 수행한다.

```powershell
New-Item -ItemType Directory -Force evidence/v2-04/field-preview | Out-Null
.\tools\build-monitor-agent.ps1
.\tools\select-test-monitor.ps1 -OutputPath evidence/v2-04/field-preview/monitor.json
$id = Get-Date -Format yyyyMMdd-HHmmss
.\gradlew.bat runFieldPreview "-PfieldPreviewId=$id"
```

프로필: ../../work/v2-04-field-preview/<id>
증거: evidence/v2-04/field-preview/<id>/preview.txt 및 screenshots/
사운드와 narrator는 시작 전 0으로 설정한다. 창이 DISPLAY1 범위를 벗어나면 실행을 중단한다.

## 요구 파일
- hall-exterior.png, hall-interior.png
- annex-exterior.png, annex-interior.png
- shelter-exterior.png, shelter-interior.png
- horizon-active.png, horizon-trace.png
- listener-warning.png
- excavation-interior.png, umbra-warning.png

manifest의 PASS SCRIPTED_REAL_CLIENT_CAPTURE 11 PNG files 및 실제 PNG 11개를 대조한다.
원본 NBT는 테스트 월드의 높은 위치에 직접 배치한다. 자연 생성 지형과 같은 외부 경관을 보장하지 않는다.
철교는 S2C cue를 직접 제공한다. 정상 수첩 발동 경로 시험은 아니다.
사람이 이미지의 실제 구도, 조명, 모델, 가독성, 텍스처 및 렌더링 결함을 검사한다. fixture PASS만으로 공포 또는 시각 품질을 승인하지 않는다.
실패 시 evidence와 로그를 보존하고 다른 ID로 새 실행을 준비한다. 기존 월드 및 증거를 삭제하지 않는다.

R20: 마지막 촬영은 별도 임시 플랫폼의 실제 Listener 개체를 서버에서 귀속 및 생성한다. 클라이언트에 해당 UUID의 살아 있는 경고 자세 개체가 5틱 연속 존재할 때 촬영한다. 이는 렌더 품질, 실제 수첩 제안, 추적 및 피해를 증명하지 않는다. 실행하지 않았다.

R23: 별도 임시 월드의 실제 폐굴착실 NBT 내부 및 암영체 경고 자세를 추가 촬영한다. 암영체는 수동 제작한 지하 fixture에 귀속 후 생성하며 조명 조건과 이전 예약 종료를 확인한다. 이는 일반 채굴 발동·자연 생성·실제 추적 및 피해를 입증하지 않는다. 실제 실행 NOT RUN.
