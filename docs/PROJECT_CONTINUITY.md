# 《네가 없는 동안》 / WHILE YOU WERE AWAY — 프로젝트 연속성 기준

- 문서 상태: **향후 작업의 운영·기획 기준**, 2026-11-02 확인 및 기록.
- 목적: 채팅 세션·모델 변경·컨텍스트 압축으로 요구사항과 결정 이력이 사라지는 것을 방지한다.
- 적용: **현재 진행 중인 V2-03 작업이 종료된 후 작성하는 다음 작업지시서부터**. 기존 V2-03 범위·완료 조건에 소급 적용하지 않는다.
- 주의: 이 문서의 작성은 production 콘텐츠 구현, 인간 플레이테스트, 0.3.2 승격, 검증 PASS를 뜻하지 않는다.
- 원문 대화 전체를 저장소에 복제하지 않았다. 사용자가 제공한 세션 기록에서 합의된 요구와 이후 수정 사항을 추렸으며, 독창적 예시는 계획으로 표시한다.

## 요구사항 단위 이력·누락 추적

요약 문서는 원문 전체의 완전한 대체물이 아니다. [REQUIREMENTS_TRACEABILITY.md](REQUIREMENTS_TRACEABILITY.md)의 항목 ID를 작업 범위·코드·검증 증거에 연결하고, [CONTINUITY_AUDIT.md](CONTINUITY_AUDIT.md)의 열린 GAP을 계속 관리한다. 현재 작업인 V2-03에 소급 적용하지 않는다. 누락이 발견되면 지우지 않고 기록한다.

**원본 41,427행 전수 대화 구간 감사:** [HISTORICAL_SESSION_AUDIT_20260909_0916.md](HISTORICAL_SESSION_AUDIT_20260909_0916.md)를 읽고, 실제 요구 55개는 [REQUIREMENTS_TRACEABILITY.md](REQUIREMENTS_TRACEABILITY.md)를 확인한다. 다른 세션과 외부 첨부는 별도 범위다.

## 1. 읽는 순서와 충돌 해결

1. 각 작업을 시작하기 전 실제 원격 브랜치·HEAD·소스·테스트 증거를 조회한다. **런타임 구현 사실은 현재 코드와 실행 증거만이 증명**한다.
2. 현재 작업지시서의 범위는 작업이 끝날 때까지 유지한다. 이후 지시서는 이 문서와 [DECISION_LOG.md](DECISION_LOG.md)의 **최신 확정 사용자 결정**을 따라야 한다.
3. 세계관의 원형과 세부 정합성은 [DESIGN_V05.md](DESIGN_V05.md)를 기준으로 한다. 이 연속성 문서는 v0.5의 세계관을 임의로 폐기하지 않는다.
4. 추가 기능·퍼즐·아이템·복선에 관한 구체 요구는 [MYSTERY_RESOURCE_EXTENSION.md](MYSTERY_RESOURCE_EXTENSION.md)와 [foreshadow-registry.json](foreshadow-registry.json)을 확인한다.
5. 작업 단계·검증 수치는 해당 단계의 최신 검증 보고와 [V2_03_CONTENT_STATUS.md](V2_03_CONTENT_STATUS.md) 등 현재 상태 파일을 확인한다. 역사 기록인 README·AGENTS.md의 오래된 「next」 문구만 믿지 않는다.
6. 충돌이 있으면 **이후의 명시적인 사용자 결정 > 이전의 사용자 결정 > 작업 문서의 제안 > 구현 편의**로 처리한다. 단, 현재 작업의 소급 변경은 사용자 지시가 있어야 한다. 기술·저장 안전성은 우선 보장한다.
7. 불명확한 사실은 확정된 것으로 고치지 않는다. DESIGN / PROPOSED / IMPLEMENTED / AUTOMATED VERIFIED / HUMAN VERIFIED / NOT TESTED 상태를 나누어 기록한다.

## 2. 작품의 변하지 않는 네 축

- **Minecraft Life:** 오버월드에서 실제 생존·탐험·채광·건축·농사·제작·철도·지도·귀환·휴식이 핵심 게임플레이다. 저녁골은 중요한 서사 장소이지 일반 월드를 대신하는 폐쇄 어드벤처 맵이 아니다.
- **Fear Engine:** 스토리를 이해하지 않아도 실제로 무서울 만큼 강해야 한다. 세계·공간·소리·괴물·위협·추격·충격·회복을 독립된 게임 경험으로 만든다.
- **Mystery Engine:** 단서→가설→모순→반례→재해석→체험형 회수의 장기 구조다. 문서 읽기나 퀘스트 마커만으로 해결하지 않는다.
- **Character/Story:** 여울·도윤·미루와 지금 살아가는 관계를 중심에 둔다. 강한 감정은 긴 설명보다 누적된 생활과 행동으로 만든다. 주민은 플레이어와 무관한 취향·일과·선택권을 가진다.

한 축을 키우기 위해 다른 축을 희생하지 않는다. **공포는 강렬하되 이야기의 부속품이 아니며, 이야기는 깊되 공포 장면을 해설하는 기능으로 축소하지 않는다.**

## 3. 반드시 보존할 세계관과 미스터리

- **A Story / 저녁골·연속기:** Continuity Graph는 원본 개인보다 **사람·장소·역할·빈자리의 관계**를 보존하려 한다. 「마지막 정상적인 하루」는 실재한 완전한 하루가 아니라 여러 날짜가 합성된 기록이다. 연속기는 무한 부활 장치가 아니다. 현재 잔존 인격은 변화할 수 있는 별개의 존재다.
- **네 축의 질문:** `DESIGN_V05.md` 13-A-1은 World·Character·Player Past와 더 깊은 Shadow를 구별한다. A Story/Player Past/Shadow 묶음에서 Character Mystery를 생략하지 않는다.
- **Player Past Mystery:** 플레이어는 세계에 처음 생겨난 빈 인물이 아니다. 이전 사건에 휘말렸으나 기억 일부를 잃었다. 초기 1인칭 기억 파편과 자연스러운 오버월드 전환을 보존한다. 과거의 의미는 장편 탐험·재방문 중 점차 드러난다. **미래의 비밀을 지금 임의로 확정하지 않는다.**
- **Shadow / Observer Mystery:** 본편과 평행한 미해결 계층이다. Observer는 모든 괴물의 주인, 연속기 제작자, 저녁골 붕괴의 만능 원인, 전투형 보스가 아니다. 모든 비밀을 하나로 합치지 않는다.
- **귀로꾼(기존 엔티티 Wayfarer/Returner):** 돌아가는 **경로와 행동**이 중심이다. 경로 방해 시 관찰 가능한 경고·위기·회복이 발생한다. 이유 없는 무작위 스토커나 플레이어 사냥 AI로 바꾸지 않는다. Return Network는 별도 사건/설비 연동 체계이며 귀로꾼 AI와 혼동하지 않는다.
- **NPC:** 여울은 생활·수리·기다림과 선택, 도윤은 연결·정비와 당시 선택의 책임, 미루는 서로 다른 기록과 지도·현재의 삶을 가진다. 이들의 완결된 설정과 확정 비밀은 DESIGN_V05.md를 따른다.
- **결말:** BAD 2 / NORMAL 2 / HIDDEN HAPPY 1. v0.5의 「완벽한 복원」·「빈 세계」·「문을 닫는 사람」·「보류된 내일」·「내일의 자리」 방향을 기준으로 한다. 초기 문서의 명칭 변형이 있을 경우 v0.5와 비교한다. 마지막 선택 버튼/선악 점수/수집품 100%가 아니라 조사·관계·현실의 준비·행동 결과로 판정한다. 엔딩 이후 월드·주민 삶에 변화가 남아야 한다.

## 4. 독자적 공포 미학과 규모

- **구조물:** 크기보다 건축 완성도, 실루엣, 역사, 재료·보수의 차이, 실내 사용성, 구조적 개연성, 플레이어의 재방문 동선. 단순 박스·빈 껍데기·장식 뭉치를 피한다. 구조물만 봐도 생활과 사건을 추론할 수 있어야 한다.
- **발견:** 오버월드의 지상 탐험·동굴/채굴·오래된 길/철도·마을/지도 등 복수의 관문. 필수 구조물을 순서대로 모두 찾아야 하는 체크리스트는 피한다. 자연 발견 실패를 완화할 수 있는 공정한 대체 힌트는 후속 설계 대상이다.
- **공포 강도:** 미묘한 이상만으로 완성했다고 판단하지 않는다. 독창적 괴물 실루엣·동작·경고·생존 위협·정당한 강한 점프스케어·충격 장면을 포함한다. 점프스케어는 조미료이지 금지 대상이 아니다. 반면 동일한 소리·얼굴·어둠을 이유 없이 반복하지 않는다.
- **월드가 만드는 공포:** (1) 원거리 구조물·지형의 미세한 불가능성, (2) 실제 위험을 가진 공간·행동 규칙, (3) 특정 중요 사건에서 규모를 위반하는 **대형 월드 세트피스**, (4) 사건 후 재방문해 확인할 수 있는 흔적을 구별한다. 「움직이는 철교」는 후보 장면이며 확정된 모든 사건의 대표가 아니다.
- **지속형 상흔:** 사건 발생 후 세계가 기억할 안전한 물리적 흔적을 고려한다. **사용자 건축물·저장 데이터를 파괴하거나 임의 월드 전체를 재배치하지 않는다.** 전용 구조물/전용 차원, 시각 프록시, 동의·조건이 있는 통제된 갱신을 우선한다.
- **아날로그 호러:** 단순 VHS 노이즈가 아니라 방송·기록·신호·아카이브의 신뢰성 붕괴를 Minecraft의 실제 사물로 표현한다. 타 작품의 몬스터·구조물·음원·UI·장면을 복제하지 않는다.
- **사운드:** BGM, 환경음, 위치 음향, 존재감, 경고음, 짧은 충격, 침묵, 음악적 모티프가 독립된 디렉션이다. 무음/자막 대체 경고를 제공한다. 시나리오 인물 대사는 기본적으로 **Minecraft 채팅 텍스트**로 전달한다. 음성 연기·TTS 생성은 필수가 아니다.
- **회상/시네마틱:** 1인칭·가능한 조작 유지·현재 공간과 과거의 겹침·NPC 블로킹·사운드 브리지·환경 전환 등. 카메라 강제 회전/마우스 탈취를 기본 도구로 쓰지 않는다.
- **안전한 휴식:** 일부 공간은 진짜 안전하고, 지킨 관계가 실제로 일상을 개선한다. 서사나 공포를 위해 모든 쉼터를 배신시키거나 플레이어 숙련·장비·건축을 무력화하지 않는다.

## 5. 장편의 분량과 비밀

- 프롤로그 + Act I–VII의 장편 구조.
- 본편 일반 엔딩에는 **여러 시간**, 모든 주요 비밀과 Observer를 포함한 심층 탐사에는 **며칠에 걸친 탐구를 목표**한다. 이는 실측 플레이타임이나 의무 대기일 수가 아니다.
- 짧은 수직 슬라이스는 개발 검증 구간이지 본편의 축약 목표가 아니다.
- 중요 단서는 둘 이상의 이해 경로와 재방문/재확인 기회를 둔다. 미스터리를 풀기 위해 외부 웹사이트·희귀 무작위 이벤트·모든 수집품이 반드시 필요하도록 만들지 않는다.
- 조사지·퍼즐·제작·전용 장비·실험·장기 복선과 회수는 **핵심 계획**에 남긴다. 기존 [MYSTERY_RESOURCE_EXTENSION.md](MYSTERY_RESOURCE_EXTENSION.md)의 33–81 요구를 잊지 않는다.

## 6. 현재 제작 운영 정책 (2026-11-02)

- **메인 작업자 (2026-12-07 갱신):** GPT와 Codex를 작업 성격에 따라 적절히 병행한다. Codex 일괄 금지나 고정 분담률은 두지 않는다. 사용자가 Codex 사용량 소진을 알리면 GPT가 가능한 작업을 계속한다. Codex 산출물은 독립 검수하고 실제 실행 여부를 기록한다. 기존 40% 독립 보조 작업선은 부활시키지 않는다.
- **콘텐츠 우선:** 새 기능·NPC 생활·발견 루프·공포 장면을 플레이 가능하게 통합한다. 일반 게임을 처음부터 반복 자동 플레이하는 장시간 Computer Use 탐사는 중단한다.
- **사용자 테스트:** 계획 전체의 약 **50–60% 콘텐츠 구현 시점**에 사용자가 첫 대규모 수동 Minecraft 생존·공포·청각·미적 품질 테스트를 한다. 50–60%는 테스트 수·코드 행 수·일개 작업 단위의 진행률이 아니다. 현재 전체 콘텐츠 분모 미확정이므로 **전체 구현률 UNKNOWN**.
- **계속할 기계 검증:** 컴파일·빌드·타깃 GameTest·필수 통합 경계·저장/Actor identity/checkpoint/transaction/마이그레이션·월드 보호·JAR 필수 자산 검사. 자동 통과와 인간 체감 합격은 다른 상태다.
- **아트 순서:** 과거 「기능 전부 완료 후에야 아트 시작」은 최신 정책으로 제한적으로 갱신한다. 지금부터 플레이에 필요한 **대표 건축물·대표 위협·대표 환경 공포**를 충분한 품질로 통합하되, 전체 최종 리소스팩/도시·NPC·음향 폴리싱은 후반 단계다.
- **진행 중 V2-03 예외:** 이 문서와 새 분석은 **V2-03 이후의 다음 작업지시서부터 적용**. V2-03의 목표·검증 게이트를 사후 변경하지 않는다. 다음 작업에서 현 진행도와 작업 결과를 다시 확인해 범위를 지정한다.
- **상태:** 0.3.1-dev.1, V2-01 / V2-02 PARTIAL, 0.3.2 NOT PROMOTED, Caveman HOLD. 상세/가변 값은 최신 코드와 evidence, [V2_03_CONTENT_STATUS.md](V2_03_CONTENT_STATUS.md)를 우선한다. 이 단락은 날짜가 고정된 스냅샷이다.

## 7. 반복 방지 규칙

- 작품의 역사와 가정·제안·구현·검증 상태를 혼동하지 않는다.
- 새 연출을 위해 Observer 정체를 확정하거나 귀로꾼 규칙을 바꾸지 않는다.
- 타 작품의 세계·장면을 출처 없이 사실처럼 인용하거나 복제하지 않는다.
- 저장 계약·외부 파일·OS 볼륨·개인 Minecraft 프로필을 공포 장치로 사용하지 않는다.
- 구현 진척률은 [CONTENT_ROADMAP.md](CONTENT_ROADMAP.md)에서 장별·콘텐츠별 분모를 정의한 뒤 계산한다.
- 모든 작업 종료 시 [WORK_ORDER_PROTOCOL.md](WORK_ORDER_PROTOCOL.md)의 인수인계 절차를 수행한다.

## 8. Quality direction — 2026-12-07
The user explicitly requires building-team showcase quality for architecture, grotesque detailed monsters and maximum atmospheric horror through audio. Apply [ART_AUDIO_QUALITY_GATE.md](ART_AUDIO_QUALITY_GATE.md) to new and existing assets. This strengthens the existing content-first policy; it does not authorize world damage, asset copying, audible automated testing or unsupported quality claims.

- **AI reuse (2026-12-07):** NPC/monster autonomy may reuse suitable open-source solutions at GPT/Codex discretion, not mandatory. Verify exact compatible versions, license/notices, supply chain, measurable benefits and unchanged actor/world/recovery contracts before adoption. Record evaluation and integration evidence. See [R41 initial screening](research/AI_REUSE_R41.md).

- **Codex 전달 방식 (2026-12-07, R42):** GPT가 저장소 작업지시서와 전달용 프롬프트를 작성하고, 사용자가 Codex에 직접 전달한다. 발행·전달·실행·GPT 독립 검수를 분리한다. 실행 증거 없이 위임 완료를 주장하지 않는다. 동일 범위를 중복 구현하지 않는다. 사용량 소진 통보 시 GPT 직접 작업을 지속한다.

- **2026-12-07 R56 품질 단계:** 현재 음향은 프로토타입으로 분류한다. 현 단계는 건축·위협·음향의 플레이 가능한 기능과 콘텐츠 확장을 우선한다. 후속 Codex 전체 검수에서 기존 및 신규 건축·몬스터 디자인·음향을 고도화한다. 최종 품질 목표 및 필수 기술 검증, 사용자 인간 플레이 검증은 유지한다. 실제 Codex 검수 완료를 선행 주장하지 않는다.

- **2026-12-07 R57 clarification:** GPT and Codex both target the highest achievable quality during their own implementation work. Prototype is an acceptance/status distinction, not permission to lower craftsmanship. Later comprehensive Codex review further improves and audits the delivered work; it does not replace current quality effort or required technical validation.
