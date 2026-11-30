# WHILE YOU WERE AWAY — 코드 구조·기술·안전 계약

작성일: 2026-11-30. 기준 코드: work/v2-playable-core @ 4388c72b3a6c79e1fe4721205c8efcece6632cf5.
**이 문서는 코드 경로 확인에 기반한 지도이며, 전체 코드 형식 검증이나 빌드 재실행 기록이 아니다.**

## 1. 확정 기술 스택

- Minecraft Java 1.21.1
- NeoForge 21.1.249
- GeckoLib 4.9.2
- Java toolchain 21
- mod_version 0.3.1-dev.1
- Gradle 네오포지 moddev plugin 2.0.146 (build.gradle)
- 소스 기준: [gradle.properties](../gradle.properties), [build.gradle](../build.gradle).
- 리포지터리 Java 패키지: src/main/java/io/github/whileaway.
- 런타임 등록 mod ID: whileaway. 과거 외형 자산 교체를 이유로 레지스트리 ID를 변경하지 않는다.

## 2. 현재 코드 지도

| 영역 | 주요 경로 | 확인 내용과 한계 |
|---|---|---|
| 등록·초기화 | src/main/java/io/github/whileaway/WhileAway.java | 모드 등록·콘텐츠 진입점. 상세 등록 현황은 매 WO 재검증 |
| 상태 저장 | StoryStorage.java, NarrativeData.java, SceneRecovery.java | persisted narrative, 엄격한 로드와 장면 복구 |
| 배우 동일성 | StoryActors.java, StoryActorRecord.java, CanonicalRecovery.java | UUID·generation·checkpoint·준비/재구성; 실데이터 충돌은 보호 |
| 기억 오프닝 | OpeningEvents.java, OpeningStage.java | 초기 1인칭 경로·차원 전환 로직 일부 |
| 저녁골 | CityDistrict.java, CityTransit.java, core/CityLayout.java, core/CityArtLayout.java | 도시 생성·전환·도시 상태. 계획 판본/이전 월드 변경 금지 |
| NPC | NpcEvents.java, NpcState.java, NpcNavigation.java, entity/StoryNpc.java | 여울 관련 실제 생활/귀환등 어댑터. 도윤/미루 완성 의미 아님 |
| 귀로꾼 | entity/Wayfarer.java, core/ThreatPolicy.java | 귀환 규칙·경고·위기·애니메이션. 무작위 스토커로 변경 금지 |
| 공포 결정 | core/Director.java, CityHorror.java, client/ClientScene.java, client/ClientAudio.java | 기존 사건과 표현. 전체 설계상 Fear/Audio Director는 아직 목표 |
| 조사/단서 | core/Clue.java, CityInvestigation.java | 도시 책 3종 등 초기 adapter. 일반적인 가설·퍼즐 프레임워크가 아님 |
| Return Network | ReturnNetworkEvents.java, ReturnNetworkState.java, ReturnNetworkPersistence.java | 실제 설비/귀환망 계약. 귀로꾼 AI와 동일시 금지 |
| 구조물 | content/RailSiteStructure.java, RailSiteGameTests.java, 데이터팩/템플릿 | 선택형 오버월드 철도 시설·지형 검사 |
| 시각 효과 | content/RailBeamBlock.java, RailBeamEntity.java, client/RailBeamRenderer.java | 원거리 가로보 표현. 전체 철교의 물리적 이동 아님 |
| 테스트 | *GameTests.java, core/CoreTests, tools/ 및 evidence/ | 소스·타깃·증거 연결 필요. 파일 존재 자체는 PASS 아님 |

## 3. 구조물 자연 생성에서 확인한 실제 규칙

- 두 신규 철도 시설은 whileaway:rail_site 타입과 JigsawStructure layout을 사용한다.
- RailSiteStructure.findGenerationPoint는 선택된 단일 piece만 허용한다.
- terrainFits는 회전된 bounding box의 5x5 표본을 검사한다.
- WORLD_SURFACE_WG와 OCEAN_FLOOR_WG 높이가 일치하지 않으면 거부한다.
- 표본 내 높이 차이가 2블록을 초과하면 거부한다.
- X/Z footprint가 32블록을 초과하면 거부한다.
- 생성 후보를 거부하는 조건이지, 기존 월드 블록을 삭제하거나 구조물을 옮기는 작업이 아니다.
- 기존 V2-03 자료에서 seed=203 noise 후보 37개 중 1개 허용. 실제 자연 청크 배치나 발견률은 미검증.
- 후보 희소성의 원인(물, 식생/높이맵, 지형)은 검사 전 가설로 유지한다.

근거: content/RailSiteStructure.java, [V2_03_CONTENT_STATUS.md](V2_03_CONTENT_STATUS.md), [V2_03_REVIEW_20261103.md](V2_03_REVIEW_20261103.md).

## 4. 저장·재접속·배포의 절대 불변식

1. Actor identity는 논리 storyId, instance, role, canonical UUID, generation으로 식별한다.
2. 저장 읽기에 실패하면 빈 스토리 데이터로 대체하지 않는다. 지원되지 않는/손상된 입력은 fail-closed한다.
3. PREPARED 예약과 실제 actor/entity 존재 증거를 구분한다. 불완전한 재시도는 같은 원인·식별자에 묶는다.
4. 영속 상태를 먼저 저장하고 표현 확인만 성공했을 때 게임 진행을 확정하지 않는다.
5. Idempotency(동일 이벤트 중복 방지)를 지킨다. 이미 읽은 단서·획득한 보상·완료한 체크포인트를 재실행해 중복하지 않는다.
6. 청크 언로드·서버 종료·사망·차원 이동·NPC 부재에도 진행이 잘못 완료/초기화되지 않게 한다.
7. 미지원 월드 다운그레이드는 자동 허용하지 않는다. JAR 복구와 저장 월드 이전 버전 복원은 다르다.
8. 사용자 창작물·보관함·아이템을 임의 파괴/재배치하지 않는다.
9. 영구 월드 변경이 필요하면 범위, 사전 조건, 충돌 회피, 저장 경계, 재시도와 복구를 설계한다.
10. 과거 dist 및 evidence의 immutable baseline을 덮어쓰지 않는다.

단계별 구체 저장 형식은 파일마다 차이가 있다. 2026-11-03 V2-03 상태 문서는 Save 5 / Actor optional 1 / Return Network 1 / city plan 3을 보고한다.
더 오래된 AGENTS 항목에서 Save 4 등으로 기술한 부분은 **역사적 상태**다. 새 구현 직전 실제 NarrativeData와 현재 증거를 재검증한다.

## 5. 서버/클라이언트 경계

- **서버 권한:** 실제 블록·충돌·위협·진행·월드 저장·보상·캐릭터 상태.
- **클라이언트 표현:** 일시적인 렌더·음향·화면 이상·거리별 분위기.
- 위험 경고가 클라이언트 효과만으로 누락되지 않게 별도 대체 정보(자막·자세)를 제공한다.
- 별도 표현 효과가 실패해도 서버 진실과 저장이 깨져서는 안 된다.
- 렌더링 프록시가 실제 이동 가능한 복도·차원·블록인 척 구현 범위를 과장하지 않는다.
- 멀티플레이는 싱글플레이 우선 정책 아래 별도 검증한다. 두 클라이언트 동기화 전체 PASS를 추정하지 않는다.
- GeckoLib은 엔티티 모델/애니메이션 용도다. 일반적인 차원/충돌/월드 변형 엔진이라고 가정하지 않는다.

## 6. 실험·빌드·성능

- 전용 격리 개발 월드를 사용한다. 기본 Minecraft 프로필이나 실제 사용자 저장 데이터를 직접 시험하지 않는다.
- Gradle은 해당 checkout에서 **직렬 실행**한다. 과거 동시 컴파일 출력 충돌 기록이 있다.
- 개발 Windows 클라이언트는 **시작 전에 전 사운드 카테고리 0**으로 설정한다. OS/global volume은 변경하지 않는다.
- 사용자가 지정한 보조 Windows 모니터/창 배치와 mute gate는 AGENTS.md를 따른다. 현재 환경이 동일하지 않으면 임의 가정하지 않는다.
- 실제 음향 청취 대신 파일 디코딩·파형·스케줄/거리 수치 검사로 자동 증거를 마련한다.
- Fear Director는 매 틱 전체 월드를 탐색하지 않는다. 낮은 빈도의 이벤트 판정·제한된 지역 쿼리·캐시·쿨다운을 우선한다.
- 구조물 배치 시 시드, 바이옴, 후보 좌표, 필터 이유, 실제 청크 배치, 거리, 기존 건물 보호를 구분해 기록한다.
- 무셰이더·일반 Minecraft 기본 리소스 상태에서도 단서와 위협이 읽혀야 한다.
- 임의 FPS/TPS 수치를 실측 성능 결과로 기록하지 않는다.

## 7. 주요 미구현 통합 계약

**아직 전체 구현되었다고 주장하지 않는 설계:**
- Fear Director의 TENSION/FATIGUE/UNCERTAINTY 통합 정책.
- Audio Horror Director와 전체 동적 믹싱.
- Evidence/Investigation/PuzzleState/CustomItem/KnowledgeState 일반 프레임워크.
- 도윤·미루의 전체 일상/관계/공동 작업.
- 추가 Threat군, 월드 규모의 상흔 세트피스.
- Act I–VII 완결·다섯 결말과 이후 삶.
- 전체 모드 자연 발견성과 인간 공포·미술·음향 체감.

신규 시스템별 구현은 관련 WWA 요구 ID, 해당 소스 경로, 독립 테스트, 저장 복구, 실제 플레이 영향과 묶어서 완료 판정한다.

## 8. 기술적 근거와 작업 연결

[AGENTS.md](../AGENTS.md), [WORK_ORDER_PROTOCOL.md](WORK_ORDER_PROTOCOL.md), [REQUIREMENTS_TRACEABILITY.md](REQUIREMENTS_TRACEABILITY.md), [CONTINUITY_AUDIT.md](CONTINUITY_AUDIT.md) 및 해당 subsystem의 evidence 보고서를 함께 읽는다.
이 문서는 단일 '구현 완료' 목록이 아니다. 전수 소스/CI 감사를 마쳤다고 주장하지 않는다.
