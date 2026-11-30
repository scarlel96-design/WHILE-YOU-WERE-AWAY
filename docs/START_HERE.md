# WHILE YOU WERE AWAY — 프로젝트 시작점 / 기억 비의존 인수인계

기준 작성일: 2026-11-30 (KST)
문서 유형: 개발 인수인계·색인. 새로운 런타임 구현 또는 품질 검증 증거가 아님.
기준 저장소: https://github.com/scarlel96-design/WHILE-YOU-WERE-AWAY
검토 당시 개발 기준: work/v2-playable-core @ 4388c72b3a6c79e1fe4721205c8efcece6632cf5
주의: 위 SHA는 고정된 스냅샷이다. 다음 세션에서는 반드시 GitHub 최신 원격 HEAD를 재조회한다.

## 0. 처음 열어야 할 파일

이 파일은 새 GPT·Codex·인간 개발자가 이전 대화나 모델 메모리에 의존하지 않고 프로젝트를 이해하기 위한 진입점이다.

읽는 순서:
1. 이 파일과 저장소 루트 [AGENTS.md](../AGENTS.md)를 읽는다.
2. [PROJECT_CONTINUITY.md](PROJECT_CONTINUITY.md)에서 충돌 해결, 정사, 운영 제약을 확인한다.
3. [DECISION_LOG.md](DECISION_LOG.md)에서 최신 사용자 결정을 확인한다.
4. [DESIGN_V05.md](DESIGN_V05.md)를 **상위 서사·공포 설계 원문**으로 읽는다. 별도 요약으로 대체하지 않는다.
5. [REQUIREMENTS_TRACEABILITY.md](REQUIREMENTS_TRACEABILITY.md)에서 실제 55개 WWA-* 요구 ID와 GAP을 확인한다.
6. [CONTENT_ROADMAP.md](CONTENT_ROADMAP.md), [MYSTERY_RESOURCE_EXTENSION.md](MYSTERY_RESOURCE_EXTENSION.md), [foreshadow-registry.json](foreshadow-registry.json)에서 콘텐츠·조사·복선의 미구현 범위를 확인한다.
7. [CANON_AND_EXPERIENCE.md](CANON_AND_EXPERIENCE.md)에서 장별 줄거리, 콘텐츠와 공포 경험을 빠르게 확인한다.
8. [ARCHITECTURE_AND_SAFETY.md](ARCHITECTURE_AND_SAFETY.md)에서 코드 소유 영역과 저장 안전 계약을 확인한다.
9. [ENGINEERING_PLAYBOOK.md](ENGINEERING_PLAYBOOK.md)에서 작업 절차와 검증 기준을 확인한다.
10. [STATUS_AND_NEXT_WORK.md](STATUS_AND_NEXT_WORK.md)와 최신 실제 PR/commit/evidence를 대조한다.
11. [LIMINAL_DESIGN_PROPOSALS.md](LIMINAL_DESIGN_PROPOSALS.md)는 **미채택 연구 제안**으로 읽는다.
12. [chat-history/README.md](chat-history/README.md)에서 채팅 기록 보관 규칙을 확인한다.

## 1. 절대 혼동하지 않을 사실

- **DESIGN_V05**는 설계 판본이며 Minecraft 모드 배포 버전이 아니다.
- **PLANNED/PROPOSED**는 구현이나 승인 사실이 아니다.
- 과거 SUBMITTED PASS는 현재 SHA의 재실행 PASS가 아니다.
- 자동 GameTest는 인간 공포 체감·음향·미술 품질을 보증하지 않는다.
- JAR rollback은 사용자 월드 다운그레이드를 보증하지 않는다.
- 세션 기록은 개발 증거가 아니다. 검증 증거는 해당 소스 SHA, 실행 명령, 로그, 아티팩트로 판단한다.
- 브랜치별 상태를 구분한다. 2026-11-30 문서 브랜치가 메인 개발 브랜치에 자동 반영된 것은 아니다.

## 2. 작품의 핵심 목표

작품명: 《네가 없는 동안》 / WHILE YOU WERE AWAY.
형태: Minecraft Java용 장편 생존·심리·미스터리 공포 모드.
플랫폼: Minecraft Java 1.21.1, NeoForge 21.1.249, GeckoLib 4.9.2, Java 21.

네 축은 동일하게 중요하다.
- Minecraft Life: 건축, 채광, 농사, 제작, 생존, 지도, 귀환, 탐험.
- Fear: 환경 이상, 압박, 실제 적, 공정한 추격, 충격, 회복.
- Mystery: 관찰, 기록, 비교, 가설, 반례, 실험, 재해석.
- Character/Story: 여울·도윤·미루의 현재 삶과 선택, 과거의 관계, 장편 결말.

원칙: **익숙한 Minecraft의 집·길·소리·기억·사람을 의심하게 하되, 실제 생존 규칙은 공정하게 유지한다.**
저녁골은 중요한 장편 서사 장소이지만 오버월드를 대체하지 않는다.
안전한 쉼터는 실제로 안전해야 한다. 사용자 건축과 월드를 공포 장치로 임의 파괴하지 않는다.

## 3. 정사와 창작의 기준

- 상위 정사는 [DESIGN_V05.md](DESIGN_V05.md); 구체 보존 원칙은 PROJECT_CONTINUITY.
- 저녁골의 연속기는 사람·장소·역할·빈자리의 관계를 보존하려 한다.
- '마지막 정상적인 하루'는 실제의 단일 하루가 아닌 여러 시점의 합성 기록이다.
- 현재 살아가는 NPC는 원본 과거와 다른 삶을 선택할 권리가 있다.
- World / Character / Player Past / Shadow 네 미스터리 질문 축을 보존한다.
- Observer는 본편의 만능 원인도 전투형 보스도 아니다.
- 귀로꾼(Wayfarer)은 귀환 경로와 방해·경고·위기·회복 규칙이 핵심이다.
- 프롤로그와 Act I–VII, BAD 2 + NORMAL 2 + HIDDEN HAPPY 1의 다섯 결말을 유지한다.
- 리미널 스페이스는 현재 **추가 설계 제안**이다. 장르를 전면 교체하거나 10개 장소를 자동으로 정사화하지 않는다.

## 4. 현재 운영 정책과 최신 사용자 지시

2026-11-30 현재 사용자 지시: **GPT가 주 개발자 역할을 담당하고 Codex 사용을 최소화한다.**
- GPT가 직접 코드·문서·테스트·GitHub 브랜치·PR을 처리한다.
- Codex는 직접 수행하기 어렵거나 독립 검증이 필요한 제한된 작업에 사용한다.
- 2026-11-02의 'Codex 단일 구현 작업선'과 충돌하는 운영 부분만 새 결정으로 갱신한다.
- 과거의 강제 보조 GPT 40% 분할, Caveman HOLD 해제, 자동 실행/자동 병합을 부활시키지 않는다.
- 작업은 대화/실행 단위로만 수행한다. 종료된 세션 뒤 비동기 구현을 약속하지 않는다.
- 마스터 브랜치 또는 기존 개발 브랜치에 승인 없는 병합 금지. 변경은 격리 브랜치와 검토 가능한 PR로 제출한다.
- 재개 시 유효한 최신 SHA와 사용자 확정 지시를 확인한다.

## 5. 검증 수준과 실제 상태

2026-11-30 조사 시 work/v2-playable-core HEAD는 2026-11-03의 위 SHA다.
기존 공식 검토 [V2_03_REVIEW_20261103.md](V2_03_REVIEW_20261103.md):
- 모드 0.3.1-dev.1 / V2-03 PARTIAL / 0.3.2 NOT PROMOTED / Caveman HOLD.
- 당시 제출된 build PASS, GameTest 129/129, Core 176,858 assertions. **현재 재실행 아님**.
- seed=203의 noise 후보 37개 중 1개만 허용. 실제 청크 배치·자연 발견 NOT TESTED.
- 인간 화면·공포·음향·건축 미학 NOT TESTED.
- 전체 계획 콘텐츠 구현률 UNKNOWN. 분모·가중치부터 정의한다.
- 사용자가 전체 계획 콘텐츠 약 50–60% 구현 시 첫 대규모 수동 통합 플레이를 담당한다.
- 자동 빌드, 타깃 GameTest, 저장·월드 보존 검증은 그 이전에도 유지한다.

## 6. 새 세션 재개 계약

새 세션은 '다음 작업' 요청을 받으면 다음 순서로 수행한다.
1. 최신 원격 HEAD, 열린 PR, 활성 WO, evidence 및 CI를 확인한다.
2. STATUS_AND_NEXT_WORK의 날짜를 확인하고 더 최신 결과가 있으면 갱신한다.
3. 새 WO에서 WWA-ID를 IN/OUT/DEFERRED로 구분한다.
4. 현재 작업의 고정 수용 기준을 소급 변경하지 않는다.
5. 새 기능이 실제 플레이 가능한 무언가를 추가하는지 설명한다.
6. 테스트/월드 안전을 확인하고, 원격 커밋·PR·미완료·다음 시작점을 문서로 남긴다.
7. **PASS/FAIL/PARTIAL/NOT RUN/NOT TESTED/UNKNOWN**을 혼합하지 않는다.

상세 작업 절차: [ENGINEERING_PLAYBOOK.md](ENGINEERING_PLAYBOOK.md).
오늘의 상태와 정확한 다음 조사점: [STATUS_AND_NEXT_WORK.md](STATUS_AND_NEXT_WORK.md).

## 7. 문서의 우선순위와 유지보수

충돌시 '최신 명시 사용자 결정 > 이전 사용자 결정 > 문서 제안 > 구현 편의'를 적용한다.
단, 안전·보존 계약을 침해하지 않는다. 상위 세계관 정사는 DESIGN_V05이며, 본 문서는 개요다.
**새로운 아이디어만으로 DESIGN_V05나 WWA 요구를 수정하지 않는다.**
새 확정 결정은 DECISION_LOG에 날짜·출처·이전 정책·적용 범위를 기록한다.
새 기능/수정/검증은 원본 소스와 연결한다. 원본 대화 전수 보존의 대체물이라고 주장하지 않는다.
