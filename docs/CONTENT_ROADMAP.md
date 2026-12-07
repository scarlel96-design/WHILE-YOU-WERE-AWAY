# WHILE YOU WERE AWAY — 장편 콘텐츠 지도 및 향후 구현 우선순위

상태: **기획/누락 방지용 백로그**. 2026-11-03 V2-03 결과를 반영했다. 현재 완료율 UNKNOWN. [V2-03 종료 검토](V2_03_REVIEW_20261103.md) 참조.
연속성 기준: [PROJECT_CONTINUITY.md](PROJECT_CONTINUITY.md). 구현/검증 상태는 항상 GitHub 최신 evidence·코드에서 재확인한다.

## 1. 전체 캠페인 범위

- Prologue: 플레이어의 1인칭 기억 파편 → 자연스러운 오버월드 생존.
- Act I: 작고 서로 관련 없어 보이는 오버월드 흔적·첫 NPC·첫 위협.
- Act II: 철도·신호·반복 장소·시간의 연결성 탐색.
- Act III: 저녁골의 현재 생활과 사라진 주민/과거 기록 조각의 모순.
- Act IV: 연속기의 설명을 검증하고 그 설명의 한계를 발견.
- Act V: 서로 충돌하는 마지막 하루·도윤의 선택·여울·미루의 기록 재해석.
- Act VI: 존재하지 않았던 어제·플레이어 과거·독립적인 Observer 흔적 심화.
- Act VII: 준비한 해법 실행·인물의 현재 자율성 보존·다섯 결말과 이후 세계 변화.

이 요약은 [DESIGN_V05.md](DESIGN_V05.md)의 스토리를 대체하지 않는다. 장별 내용은 확정 세부가 아닌 **계획 구분**이다.

## 2. 콘텐츠 도메인별 누락 방지 표

| 도메인 | 핵심 보존 요구 | 현재 확인 가능한 사실/불확실성 | 향후 우선 후보 |
|---|---|---|---|
| 오버월드 발견 | 지상·채굴·철도·마을/지도에서 자연스러운 복수 단서 | 폐역과 V2-03 관리소·정비 통로 템플릿 및 신규 청크 생성 연결 구현. 자연 발견·지형 품질 HUMAN NOT TESTED | 신규 구조물·지형 부합·탐색 실패 완화 |
| 구조물 미술 | 작고 정교한 랜드마크, 내부의 실제 사용, 오랜 보수·생활 흔적 | V2-03 폐역 템플릿 개선 작업이 문서화됨. 미학적 인간 평가 NOT TESTED | 역·주거·정비·오버월드 시설 품질 기준 통일 |
| 환경 공포 | 미묘한 이상+강렬한 대형 세계 사건+사건 후 안전한 흔적 | V2-03 관리소 가로보의 원거리 기울기와 단발 공간음 구현. 실제 시각·청각 NOT TESTED | 다음 단계 대형 월드 세트피스와 안전한 월드 상흔. 기존 소형 효과와 구별 |
| Threat/몬스터 | 귀로꾼의 경로 규칙, 다른 위협은 서로 다른 대응·기괴한 고유 형태 | V2-03 고유 텍스처·비대칭 보행·경고/위기 상태·고유 OGG 추가. 인간 위협/공포 평가 NOT TESTED | 귀로꾼 체감 조정, 다른 규칙을 가진 위협 prototype |
| Audio/Fear Director | 지역 음향·위협 경고·BGM·침묵·회복과 접근성 | 프로토타입 음향은 존재. 인간 청각 평가 NOT TESTED | 상태별 동적 음향·대체 시각 신호·반복 피로 제어 |
| NPC 생활/관계 | 여울·도윤·미루의 자율성·취향·작업·관계·공동 생활 | 여울 일부 루틴/귀환망, 도윤/미루 일반 생활 확장 미구현 | NPC의 일상·복합 사건·현재 의사·후일담 |
| 조사/퍼즐/아이템 | Evidence, Investigation, Puzzle State, 장비 제작·실험·대체 경로 | 초반 기록/기초 조사만 확인. 전체 계약 미구현 | 원인 기반 퍼즐·도구·재확인 경로 및 분실 복구 |
| 장기 복선 | A/B/C 등급, 초기 노출→반증→회수→재해석·엔딩 | 디자인 레지스트리에 일부 PARTIAL 항목만 기록 | 신규 구조물/오프닝/음향에 ID 기반 복선 연결 |
| 네 질문 축 | World / Character / Player Past / 더 깊은 Shadow (DESIGN_V05 13-A-1) | v0.5 설계가 존재. 심층 본편 완결 미구현 | 인과 충돌 없는 장별 사실·반례·표현 |
| 시네마틱·기억 | 1인칭, 조작 유지, 공간 중첩·전환·사운드 브리지 | 기억 오프닝의 일부 구현, 전반 장편 연출은 미구현 | 장면마다 렌더·음향·NPC·지형 안전 통합 |
| 엔딩/이후 | BAD 2 / NORMAL 2 / HIDDEN HAPPY 1, 후일담·지속 월드 | 설계. 전체 실 플레이 검증/구현 미완료 | 엔딩 조건/분기/준비와 월드 결과 먼저 구현 |
| 성능/호환 | 기본 PC·무셰이더, 세이브/플레이어 월드 보호 | 전체 실환경 인간 플레이 NOT TESTED | 프록시 수·렌더 거리·서버/멀티플레이 상태 분리 |

## 3. 단계별 전략

**V2-03 보고된 최종 상태: PARTIAL (2026-11-03)**  
[종료 검토](V2_03_REVIEW_20261103.md)와 [콘텐츠 현황](V2_03_CONTENT_STATUS.md)을 읽는다. 마지막 지형 보강은 GameTest 129/129 및 core 176,858 PASS가 보고되었으나 실제 자연 청크 배치는 NOT TESTED이다. seed=203 표본 37개 중 1개만 허용되어 생성 밀도·발견성을 우선 확인해야 한다. V2-03 수용기준을 소급 변경하지 않는다.

**V2-04부터: 콘텐츠 중심 연속 구현**
- 1순위: 실제 탐험 동선과 고품질 장소를 연결한다. 소규모 구조물·지형 탐색·공정한 발견·장기 복선의 자리까지 설계한다.
- 병행 핵심: 귀로꾼 등 실재하는 Threat의 외형·행동·사운드가 실제 공포를 만들게 한다. 고유 위험 신호는 일관되게 유지한다.
- 대표 장면: 원거리 공간 이상과, 장면 이후 흔적이 남는 대규모 세트피스를 **서로 다른 작업 단위**로 취급한다. 게임이 아닌 문서/효과음 리스트만으로 완료하지 않는다.
- 생활/미스터리: 여울·도윤·미루의 자율적 활동, 오버월드↔저녁골 탐사, 퍼즐·조사·장비가 함께 누적되도록 한다.
- 후반 본편: 플레이어 과거의 회수, 교차 기록, 기록관/연속기의 실제 원리, 다섯 엔딩·후일담. 모든 비밀의 해답을 미리 강제 확정하지 않는다.
- 마지막 통합: 임시 자산을 교체하는 전체 리소스팩/환경/음향/시네마틱 폴리싱, 사용자 경험 결과에 따른 조정, 릴리스 평가.

## 4. 50–60% 통합 플레이테스트의 판정

- **분모 확정 전 완성률 = UNKNOWN**.
- 기능별 구현/실제 접근 가능한 플레이 경로/콘텐츠 분량을 세분화하고, 전체 분량을 먼저 고정한다.
- 자산 수·클래스 수·GameTest 수·한 WO 완료율로 대체하지 않는다.
- 각 항목에 PLANNED / IN PROGRESS / IMPLEMENTED / AUTOMATED VERIFIED / HUMAN VERIFIED / NOT TESTED 및 근거 경로를 기록한다.
- 전체 구현 콘텐츠가 약 50–60%가 되면 사용자가 일반 Minecraft를 직접 플레이한다. 배포 가능한 JAR, 의존성, 새 월드/기존 월드 안내, 평가용 지침, 알려진 제한 사항을 제공한다.
- 목표 이전에도 컴파일·저장 안정성·Actor·checkpoint·transaction·월드 보호·필요한 자동 통합 검사는 지속한다.
- 인간의 공포/청각/미적 품질은 자동 테스트로 PASS 처리하지 않는다.

## 5. 설계 작업의 품질 게이트

- **장소:** 원래 용도·동선·실제 사용 가능성·기억성·반복 방문 의미·장기 복선의 ID.
- **괴물:** 독특한 실루엣·애니메이션·음향·학습 가능한 규칙·실제 위기와 회복·성능.
- **환경 장면:** 장면 목표·사전 전조·거리·플레이어가 할 수 있는 행동·일관된 위협 신호·종료 후 흔적·충돌 및 저장 안전성.
- **미스터리:** 관찰 사실·기대 가설·반례·재확인·장면 회수·중요한 비밀의 독립성.
- **NPC:** 일상과 선택권·플레이어 부재 시 일관성·기존 actor 동일성·감정의 원인.
- **엔딩:** 준비와 선택의 인과·플레이어 숙련 존중·후일담·월드 지속성.

위 게이트의 "품질"은 구현 여부와 별도로 인간 평가에서 확인한다. 프로그램이 실행된 사실만으로 공포·감동·미감을 확인했다고 주장하지 않는다.

## 6. 2026-11-30 V2-04 field experiment candidate

R05 (PR #10) is a separate branch from R04: Linux/Windows 133/133 GameTests each; 36 actual candidate observations, one passage start with physical signature, zero office starts. GAP-010 remains OPEN. R06 adds a portable comparison of actual lit/dark copper bulb states at the two existing facilities, using the vanilla lever and local sign geometry. Its CI and human play remain unverified. See [R06](work/V2-04-R06.md). R05 and R06 require a combined verification before integration; no release or completion-rate change.

## 7. 2026-11-30 V2-04 integrated field echo candidate

R07 combines the R05 worldgen survey and R06 field experiment in a separate candidate, preserving the two original PRs. R05 reported real candidate observations: 36, one passage start and physical signature, no office starts. R06 Linux/Windows logs each confirm 135/135 GameTests; Linux assets 10,908. R07 adds a private, item-transition-gated atmospheric knock with a text equivalent after the second contrasting passage lamp observation. No causal lore claim or campaign gate. Combined CI is pending. GAP-010 and human experience remain OPEN/NOT TESTED. See [R07](work/V2-04-R07.md). Overall content percentage remains UNKNOWN.

## 8. 2026-11-30 V2-04 passage approach candidate

R07 combined CI passed: Linux/Windows 135/135 each, 10,910 asset assertions; actual 36 placement samples repeated with the same single passage signature. R08 adds per-candidate placement and layout/terrain/biome replay evidence plus a kit-independent, natural passage entry–interior–return atmosphere event. No new structure or dimension; no danger or physical geometry change. Combined CI pending; GAP-010 OPEN. See [R08](work/V2-04-R08.md). Overall completion remains UNKNOWN.

## 9. 2026-11-30 V2-04 repeated waiting hall candidate

R08 Linux/Windows 136/136 each and 10,912 asset assertions passed; 36 real placement samples, 1 passage signature, zero office starts. Replay: 18 heightmap mismatches, 16 relief rejections, one biome rejection, one accepted; four overlapping placement rejections. R09 adds an independent 15×7×19 natural structure with repeated 02 room markings, visible vanilla magma hazard, two bypasses and two exits. The survey now requires 54 facility candidates including the existing 36. Combined CI and actual hall placement pending. No dynamic spatial change, new Threat, or human quality verification. GAP-010 OPEN. [R09](work/V2-04-R09.md).

## 10. 2026-12-01 V2-04 waiting hall ceiling echo candidate

R09 verified Linux/Windows 139/139 each, 17,143 asset assertions and deterministic NBT reproduction. Natural survey 54 candidates: one passage and one hall with physical signatures, no office starts. R10 adds player-local warning, bounded overhead tile rendering and voluntary exit/recovery in the existing natural hall. No structure, terrain, collision, damage or story-save change. New packet and client option; combined CI pending and real client rendering NOT TESTED. GAP-010 OPEN. [R10](work/V2-04-R10.md).

## 11. 2026-12-01 V2-04 waiting hall pressure candidate

R10 actual CI passed Linux/Windows 141/141 each, 17,146 asset assertions and deterministic NBT reproduction. Natural survey retains 54 candidates, one passage and one hall physical signature. R11 adds a single warned server-side 2 HP generic damage request inside the marked yellow boundary during the existing hall anomaly; 40-tick grace, retreat cancellation, health/peaceful/encounters/geometry guards, server opt-out and no extra damage on the two aisles. Existing magma damage is separate. No new monster, NBT, terrain, story-save or packet change. Four JUnit and two GameTests added; new CI and actual player damage delivery pending. GAP-010 OPEN. [R11](work/V2-04-R11.md).

## 12. 2026-12-01 V2-04 folded figure candidate

R11 actual CI passed Linux/Windows 143/143 each, 17,149 asset assertions and 54 natural candidates with passage/hall signatures. R12 adds a distinct short-lived no-save hall creature, separate mesh/atlas and four animated poses, warning/approach/windup/retreat rules, one melee attempt, and an optional variant mutually exclusive with the same visit pressure pulse. Two JUnit and two GameTests added including a mock-player damage adapter test. New CI pending; real connected player, pathfinding, appearance, audio and human experience NOT TESTED. GAP-010 OPEN. [R12](work/V2-04-R12.md).

## 13. 2026-12-01 V2-04 folded figure lifecycle candidate

R12 actual CI passed Linux/Windows 145/145 each, 17,187 asset assertions and 54 natural candidates, including mock-player pressure damage. R13 adds absolute expiry, visit-owned creature cancellation, bounded path acceptance, push prevention, final melee rechecks and progressive warning/windup animation. Five GameTests cover real placement and mock-player shared behavior, synthetic path guards, ownership, serialization and expiry; new CI pending. Connected multiplayer, actual chunk unload, natural visit full pursuit, client rendering, load and human experience NOT TESTED. Original audio and further location content deferred. GAP-010 OPEN. [R13](work/V2-04-R13.md).

## 14. 2026-12-01 V2-04 observation annex candidate

R13 actual CI passed Linux/Windows 150/150 each, 17,188 asset assertions and 54 natural candidates with passage/hall signatures. R14 adds a distinct 13×6×15 observation annex with paired sealed booths, contradictory same-time records, vanilla switchable lights, two valid alignment solutions and a notebook-local comparison cue. Adds original 0.5-second figure_unfold Vorbis warning with silent decode and remote SHA256 verification. Three GameTests and one JUnit method, deterministic annex NBT, 72 candidate survey, retained old terrain protections. New CI pending; client interaction, sound quality, natural annex discovery NOT TESTED. GAP-010 OPEN. [R14](work/V2-04-R14.md).

## 15. 2026-12-02 V2-04 annex gaze paradox candidate

R14 actual CI passed Linux/Windows 153/153 each, 20,839 asset assertions and 11 audio decodes. Natural survey 72 candidates, passage/hall signatures only; annex 0/18 (12 heightmap mismatch, 6 relief rejection). R15 adds a private, non-physical gaze-dependent silhouette between two intact sealed booths, 12-tick observation/10-tick look-away transitions, 160-tick limit and session rate limit. Extends the notebook to report the nearest loaded start for each of four facility types. Survey expands to 90 candidates without changing terrain protection or NBT. Three JUnit and two GameTests added, new CI pending. Client rendering, connected interaction, and natural annex discovery remain NOT TESTED. GAP-010 OPEN. [R15](work/V2-04-R15.md).

## 16. 2026-12-05 V2-04 return shelter candidate

R15 actual Linux/Windows 155/155, 20,839 assets and 11 audio decodes PASS. Natural survey 90 candidates, three starts/signatures, including first observation annex at seed 1482 chunk (99,5). R16 adds compact 9×6×11 return shelter with usable crafting/storage/furnace furniture, open exits, optional cross-site handover records and a fifth notebook search type. Existing terrain policy retained; 108 natural candidates required. One JUnit and three GameTests added, asset and reproducibility checks extended. New CI pending. Actual client, human recovery and new natural shelter NOT TESTED. GAP-010 OPEN. [R16](work/V2-04-R16.md).

## 17. 2026-12-05 V2-04 horizon event candidate

R16 actual Linux/Windows 158/158, 22,723 asset assertions, 11 audio decodes, 108 natural candidates with four physical signatures including first return shelter (seed 81057 chunk -21,-22). R17 adds a player-local 64-block segmented floating railway with warning/active/recovery, 455-column loaded-sky gate, optional settings, bounded session and notebook-only completion trace. Four JUnit and three GameTests added. New CI pending. Existing terrain and save contracts unchanged. Real client, connected gameplay, human fear, physical persistent scar and full Fear Director NOT TESTED/DEFERRED. GAP-010 OPEN. [R17](work/V2-04-R17.md).

## 18. 2026-12-06 V2-04 horizon trace candidate

R17 actual Linux/Windows overall FAIL at compileTestJava (Minecraft BlockPos dependency in JUnit); GameTest 161/161 both, Linux 22,729 asset assertions and 108 natural candidates/four physical signatures PASS. R18 extracts pure Java column gate, adds notebook-local completion/departure/revisit trace and three stationary railway remnants, iron rail detail, two new GameTests and explicit isolated Windows capture fixture for eight PNGs. New CI pending. Actual screenshot capture, connected gameplay, original horizon audio, physical scar and independent threat NOT RUN/DEFERRED. GAP-010 OPEN. [R18](work/V2-04-R18.md), [capture](work/V2-04-FIELD-PREVIEW.md).

## 19. 2026-12-06 V2-04 Listener threat candidate

R18 actual full Linux/Windows PASS, 163/163 each, 22,737 assets, 11 audio decodes, 108 natural candidates/four signatures. R19 adds independent low quadruped with original geometry/atlas/three animations, movement-sensitive bounded pursuit, quiet escape, warned single strike, facility/overlap guards and cooldown. Four JUnit and two GameTests added. New CI pending. Actual connected movement, damage, renderer and screenshots NOT TESTED. Dedicated audio and full Fear Director deferred. GAP-010 OPEN. [R19](work/V2-04-R19.md).

## 20. 2026-12-06 V2-04 encounter coordination candidate

R19 actual Linux/Windows 165/165, 22,792 asset assertions, 11 decodes, atlas reproduction and 108 natural candidates/four signatures PASS. R20 adds two original locally decoded Vorbis cues, five-kind session-local exclusion and 200-tick recovery, canonical reading/chase gate, deferred annex presentation, ninth real-client capture target, three JUnit and two GameTests. New CI pending. Actual client capture, connected gameplay and hearing/visual quality NOT TESTED. Full Fear Director and independent discovery expansion deferred. GAP-010 OPEN. [R20](work/V2-04-R20.md).

## 21. 2026-12-06 V2-04 deep mining anomaly candidate

R20 verified Linux/Windows 167/167, 22,802 asset assertions, 13 audio decodes, 108 natural candidates and four physical signatures. R21 implements an independent mining-based discovery route from DESIGN_V05 §§26/36: confirmed rock removals, recent three-strike cadence, a fourth extra strike and three rising rock fragments in a read-only existing cave alcove. No notebook or railway prerequisite, new structure or world mutation. Sixth encounter reservation and client opt-out. Three JUnit and two GameTests added; new CI pending. Actual connected mining, cave discovery frequency, human/client quality NOT TESTED. Dedicated underground structure deferred; GAP-010 OPEN. [R21](work/V2-04-R21.md).

## 22. 2026-12-06 V2-04 abandoned excavation candidate

R21 verified full Linux/Windows CI 169/169, 22,811 assets, 13 audio decodes and 108 natural candidates/four signatures. R22 adds 9×6×11 underground excavation NBT with work furniture, shift records, optional notebook comparison and workerless cart presentation. Separate single-chunk dry rock/air noise-column and mouth gate, separate protected block tag, 126 survey candidates, three JUnit and three GameTests. New CI pending. Natural excavation placement, existing-world boundary regression, final cave accessibility, real client/capture and human experience NOT TESTED. GAP-010 OPEN. [R22](work/V2-04-R22.md).

## 23. 2026-12-06 V2-04 Umbra candidate

R22 verified Linux/Windows 172/172, 24,779 assets and 13 decodes. 126 survey candidates/four existing signatures; excavation 0/18, 12 footprint and 6 entrance rejections. R23 adds an independent light-sensitive underground entity after a completed deep echo, original 15-bone model/atlas/three animations, warned single strike, bright-light escape, common eight-kind encounter exclusion, four JUnit and two GameTests. Adds two isolated screenshot targets (11 total). New CI pending. Actual client/capture/connected gameplay NOT TESTED. Excavation placement unchanged; GAP-010 OPEN. [R23](work/V2-04-R23.md).

## 24. 2026-12-07 V2-04 excavation search candidate
R23 verified Linux/Windows 174/174, 24,834 assets, 13 decoded cues, 126 natural candidates and four physical signatures. Excavation still 0/18 (12 footprint, 6 entrance); signal office 0/18 (9 heightmap, 8 relief, 1 biome; 3 placement rejections overlap). R24 preserves a valid original rigid piece, then evaluates at most 90 additional origins within its candidate chunk and allowed depth. Retains rock/air/fluid/floor/mouth/biome gates, adds final-block approach observation and parser contract plus three JUnit cases. New CI pending; actual natural accessibility, existing-world boundary, original Umbra/cart cues, client capture and human experience NOT TESTED or DEFERRED. GAP-010 OPEN. [R24](work/V2-04-R24.md).

## 25. 2026-12-07 V2-04 quality and office candidate
R24 exact-head CI PASS 174/174 each, 24,834 assets, 13 audio decodes and 126 natural samples/four signatures. Excavation 0/18, all entrance rejected; zero open approaches. R25 adds user-confirmed quality gate, opt-in bounded office terrain search and Umbra layered geometry, atlas and animation revision. Existing structure geometry/save/encounter rules retained. New CI and actual visual quality pending. Original dedicated cues and excavation discovery remain deferred; GAP-006/010 OPEN. [R25](work/V2-04-R25.md).

## 26. 2026-12-07 V2-04 original underground horror cues
R25 verified Linux/Windows 174/174, 24,848 asset assertions, 13 audio decodes and 126 natural candidates/four signatures. Office one layout accepted but placement rejected; excavation zero. R26 adds three original Vorbis cues, remote silent decode and pinned SHA-256, registration and Korean/English subtitles. Umbra warning and windup replace generic sounds. Cart cue starts once at movement onset and stops on cancellation; cart art adds bracing and patina. New integrated CI pending. Actual listening, spatial perception, client capture, architecture redesign and natural discovery remain NOT TESTED/DEFERRED. GAP-006/010 OPEN. [R26](work/V2-04-R26.md).

## 27. 2026-12-07 V2-04 return shelter architecture revision
R26 exact-head Linux 174/174, 24,860 assets, 16 decodes PASS. Windows and final survey pending at R27 start. R27 preserves original template, adds 9x8x11 pitched-roof revision at same footprint, new materials, beams, furniture, unchanged records/workstations and open route. New starts use revision; recognizer supports both heights. Adds offline checks, reproducible NBT and rotated GameTest. New CI and actual client capture pending. GAP-006/010 OPEN. [R27](work/V2-04-R27.md).

## 28. 2026-12-07 V2-04 observation annex architecture revision
R27 exact-head Linux/Windows 175/175 each, 26,670 assets, 16 audio decodes; 126 survey samples/four physical signatures including shelter. R28 adds immutable parallel 13x9x15 annex revision with raised technical roof, portals, structural ribs, vestibule/booth equipment and restrained lighting. Original sealed booth envelope, puzzle, record, route and apparition clearances preserved. Both heights recognized; old template retained. Source checks plus offline comparison and rotated GameTest; new CI pending. Real client/human quality and existing-world boundary NOT TESTED. GAP-006/010 OPEN. [R28](work/V2-04-R28.md).

## 29. 2026-12-07 V2-04 waiting hall revision
R28 Linux/Windows 176/176, 30,592 assets, 16 audio decodes; 126 candidates/four signatures. R29 adds separate 15x9x19 hall with raised roof monitor, repeated structural bays, seating, tinted glazing and varied fixed lights. Floor/hazard/bypasses/exits/eight signs and echo/figure clearances preserved. Both heights recognized; old template retained. Source checks, offline comparison and rotated GameTest; integrated CI pending. User directs flexible GPT/Codex use; no fixed split or blanket Codex ban. Actual client/human quality NOT TESTED; GAP-006/010 OPEN. [R29](work/V2-04-R29.md).

## 30. 2026-12-07 V2-04 discovery search revision
R29 Linux 177/177, 36,335 assets, 16 decodes; survey 126 candidates/four signatures, office and excavation zero starts. R30 preserves accepted original/coarse choices, adds exhaustive single-chunk excavation origins at integer Y -48..-13 (max 1,729 including original; mouth-first additional search), and office dense offset fallback (264 additional positions, existing terrain/biome/anchor gates plus no new footprint chunks). Cache surface/floor queries. Expand only diagnostic survey regions for office and excavation 6->12 per seed; no structure-set or generation-density change. New tests and actual survey pending. GAP-010 OPEN, client art/fear NOT TESTED. [R30](work/V2-04-R30.md).

## 31. 2026-12-07 V2-04 office art and excavation failure diagnostics
R30 Linux/Windows 177/177, 36,335 assets, 16 decodes; 162 candidates, 13 starts/12 signatures. Office 2/36, excavation 7/36, 3 OPEN/4 BLOCKED and one missing physical signature (seed203 region0,-1). Survey FAIL retained. R31 adds final-state cell and timing diagnostics only, not a speculative generation fix. Office same-footprint 19x10x17 sparse v2 revision, original beam/rail/sign/lamp/lever/workstations and template retained; new starts use v2. New rotated GameTest/asset comparisons. CI and actual client pending; GAP-006/010 OPEN. [R31](work/V2-04-R31.md).

## 32. 2026-12-07 V2-04 excavation art and biome-risk guard
R31 exact-head Linux/Windows 178/178, 38,579 assets, 16 decodes; 162 candidates/13 starts/12 signatures; excavation 3 OPEN/4 BLOCKED, confirmed final clay, moss, geode materials, absent floor, water and vines. R32 checks all local biome quarts around room and mouths for lush-cave risk (conservative hypothesis, not proof of cause), preserves all prior terrain/protected-block gates, raises survey blocked approaches to failure. Separate 9x6x11 excavation v2 adds structural bays, aged masonry, fittings, light contrast; exact cart volume/records/workstations retained. Source checks and new tests, CI pending. GAP-006/010 OPEN. [R32](work/V2-04-R32.md).

## 33. 2026-12-07 V2-04 passage art and excavation foundation guard
R32 Linux/Windows 179/179, 39,914 assets, 16 decodes; 162 candidates, 10 starts/10 signatures; excavation 4 starts (3 OPEN/1 BLOCKED), three prior blocked starts no longer generated, all prior open sites retained. Final gate FAIL, seed203 region0,2 absent mouth floor. R33 generation-only three-layer predicted rock foundation for one dry mouth; unchanged final survey floor and prior biome/terrain/protection contract. Hypothesis, not verified cure. Separate 17x9x21 passage v2 retains stair lanes, tracks, sign, lamp, workshop and protection; source checks plus rotated GameTest and offline comparison. CI pending. GAP-006/010 OPEN. [R33](work/V2-04-R33.md).

## 34. 2026-12-07 V2-04 station art and story signature survey
R33 Linux/Windows 180/180, 43,271 assets, 16 decodes, 162 candidates/10 starts/10 signatures; excavation remains 3 OPEN/1 BLOCKED at seed203 region0,2. Three-layer guard did not resolve the final-world defect. Stop speculative threshold changes; GAP-010 OPEN. R34 separate 19x10x19 station v2 retains exact story fixtures, loot NBT, tracks and entrance, adds facade and platform structure, roof trim and fittings. New starts use existing rail_sites protected processor (old station used minecraft:empty); no changes to prior template, saved starts, placement density or story logic. Add rotated protected-placement GameTest, asset comparison and station natural signature survey 18 additional samples (180 total). CI pending; actual client/old-world boundary NOT TESTED. [R34](work/V2-04-R34.md).

## 35. 2026-12-07 V2-04 dispatch archive candidate
R34 Linux 181/181, 56,587 assets, 16 decodes; Windows and survey pending at start. R35 introduces independent 13x8x13 dispatch archive, paired same-time departure/arrival records, vanilla lamp/lever reproduction and one site-local notebook comparison. Optional private knock uses existing cue and coordinator; no causal conclusion or story gate. New natural placement uses existing conservative terrain and protected processor, 18 added survey candidates (198 total). No changes to prior structures, schema or excavation failure gate. New tests and offline checks pending CI. GAP-006/010 OPEN. [R35](work/V2-04-R35.md).

## 36. 2026-12-07 V2-04 dispatch echo and discovery refinement
R35 Linux/Windows 183/183, 59,487 assets, 16 decodes; 198 candidates/15 starts/15 signatures; archive 0/18 (10 relief, 8 heightmap mismatch), excavation 3 OPEN/1 BLOCKED. R36 archive opts into existing bounded nearby terrain search without weakening gates; survey archive 12 regions/seed (216 total). Private 140-tick dispatch echo: departure metal sound, reply at arrival, brief private smoke, silence/recovery, item-local completion. Existing cue and vanilla sound reuse, not dedicated audio assets; no block/actor/campaign writes. Retriable incomplete echo, optional config, held item/geometry/encounter/position guards and cooldown. Tests added; CI/client/human quality pending. GAP-006/010 OPEN. [R36](work/V2-04-R36.md).

## 37. 2026-12-07 V2-04 dispatch audio and compile repair
R36 exact-head Linux/Windows/survey FAIL at compileJava, missing BlockPos import in DispatchNotebook.java:61. No R36 GameTest or natural placement result. R37 restores import, stages three original positional mono Vorbis cues (1.25/1.45/1.10 s) with silent decode and pinned bytes/hash; staging run 47776934416 PASS. Replaces reused sounds; existing cue times, volume gain, subtitles, context and cancellation unchanged. Nominal cue duration bounds verified; already-sent short sounds can finish after cancel. No new geometry or generation changes. Final integrated CI pending. GAP-006/010 OPEN. [R37](work/V2-04-R37.md).

## 38. 2026-12-07 V2-04 distant collapse candidate
R37 Linux/Windows 184/184, 59,510 assets, 19 decodes; 216 candidates/19 starts/19 signatures including archive 4/36 across all three seeds. Excavation 3 OPEN/1 BLOCKED; survey FAIL. R38 adds separate 49-block-wide seven-bay distant platform collapse, 240 ticks, guarded loaded sky volume and client opt-out. Trigger after completed dispatch echo and departure >=64, item-local completed server event record. No terrain/actor/collision changes or canonical answers; safe physical world scar remains OUT/DEFERRED. Existing cues reused; client/CI and human QA pending. WWA-WORLD-05 PARTIAL, GAP-006/010 OPEN. [R38](work/V2-04-R38.md).

## 39. 2026-12-07 V2-04 collapse return investigation
R38 Linux 185/185, 59,513 assets, 19 decodes; other CI pending at start. R39 adds departure >=48 and return <=12 notebook interaction, separate 100-tick sequence, three guarded nonphysical fragments and additive examined record. Retain original collapse and archive evidence, same-site replay guard, server/client opt-out, no world mutation. New packet and tests; actual client and CI pending. WWA-WORLD-05 PARTIAL; physical scar still deferred, GAP-006/010 OPEN. [R39](work/V2-04-R39.md).

## 40. 2026-12-07 V2-04 Yeoul ordinary-life expansion
R39 Linux 186/186, 19 decodes, build PASS but asset FAIL from concatenated localization key. R40 explicit complete keys and final asset summary after all checks; no gate relaxation. Settled layout-v3 Yeoul adds morning/evening walks, seven-task pure schedule, actual arrival-sensitive dialogue, blocked target home fallback and actual bench check. Legacy routes, identity, Return Network priority, dependency and path budgets unchanged. New pure tests and authored route checks; real navigation and CI pending. Doyun/Miru deferred. GAP-006/010 OPEN. [R40](work/V2-04-R40.md).

## 41. 2026-12-07 V2-04 resident AI boundary
R40 Linux 186/186, 19 decodes, build PASS but asset FAIL from a second concatenated return key; R41 fixes source, retains verifier. User authorizes optional open-source AI reuse; [screening](research/AI_REUSE_R41.md) identifies SmartBrainLib 1.16.7 as candidate, no import. New shared pure priority selector used by Yeoul, loaded-only standing guard and more accurate dialogue. Doyun/Miru independent five-slot candidate routines, no actor creation. New tests pending exact CI; GAP-006/010 OPEN. [R41](work/V2-04-R41.md).

## 42. 2026-12-07 V2-04 canonical resident implementation order
R41 Linux 188/188, 59,545 assets, 19 decodes, build and localization PASS. Windows/survey pending at start. User confirms user-mediated Codex handoff. R42 GPT inspected current actor identity, storage, checkpoint, Yeoul-specific witness/dependency and Return Network boundaries. Issue [CODEX-R42](work/V2-04-R42-CODEX.md) for independent Doyun then Miru resident integration, with staged lifecycle and preservation gates. No production source changes in GPT order; CODEX NOT RUN, NPC runtime not implemented. GAP-006/010 OPEN. [R42](work/V2-04-R42.md).

## 54. 2026-12-07 V2-04 postal echo
R53 Linux/Windows/stage PASS; natural survey FAIL seed203 postal signature and existing excavation access. R54 adds failed-post signature diagnostics and optional private B-08 echo using existing audio, site-local typed evidence, config and shared encounter reservation. CI, root cause, real client quality and dedicated audio pending. R42 reserved. [R54](work/V2-04-R54.md).

## 55. 2026-12-07 V2-04 postal audio and decoration ordering candidate
R54 Linux 197/197, 67,716 assets, 25 audio decodes; Windows/stage success. Seed203 postal obstruction includes spruce leaves; excavation BLOCKED persists. R55 three original postal cues, silent synthesis validation and pinned metadata, localized subtitles, future postal generation step experiment after vegetation with unchanged protection/signature and leaf regression. New CI, natural resolution, client and human quality pending. R42 reserved. [R55](work/V2-04-R55.md).

## 56. 2026-12-07 V2-04 lost property depot
R55 Linux/Windows 197/197, Linux 67,729 assets/28 silent decodes; survey 288 candidates/36 starts/36 signatures, prior postal signature now PASS; excavation BLOCKED remains. User classifies audio as prototype, later comprehensive Codex art/monster/audio review; playable content first. R56 adds independent 13x8x13 depot, three same-site records, loaded-only notebook and strict survey expansion. New CI, natural discovery, encounter and human quality pending. [R56](work/V2-04-R56.md).

## 57. 2026-12-07 V2-04 Unclaimed depot apparition
R56 Linux/Windows 198/198, 70,627 assets/28 silent decodes, 324 candidates/42 starts/39 signatures; three depot signature failures and existing excavation blockage. R57 adds exact failed-depot diagnostics, gaze-triggered nonphysical case apparition with private client render, bounded state/cleanup and typed site-local record. User clarifies highest quality now, later Codex refinement not a lower target. New CI and client quality pending; no speculative repair. [R57](work/V2-04-R57.md).

## 58. 2026-12-07 V2-04 independent ledger audit
R57 Linux/Windows 198/198, Linux 70,646 assets and 28 silent decodes; stage PASS, survey in progress at inspection. R58 adds optional B-08/L-12 two-site physical sign rechecks, typed pair-local evidence and atomic invalidation on source changes. Adds three omitted locations to loaded-only notebook discovery list (10 total). Integrated CI and actual gameplay pending; natural generation gate unchanged. [R58](work/V2-04-R58.md).

## 59. 2026-12-07 V2-04 waterworks physical puzzle
R58 Linux/Windows 199/199, 70,671 assets and 28 silent decodes; survey 324 candidates/42 starts/39 signatures, three depot log obstructions and prior excavation blockage. R59 adds isolated protected-log fixture without loosening protection. Independent 11x8x11 W-03 waterworks with two authored records and real simultaneous cauldron-level reproduction, dedicated open-land biome tag, loaded-only discovery, 360 candidate survey and preserved safety. CI, natural discovery and actual player/art quality pending. [R59](work/V2-04-R59.md).

## 60. 2026-12-07 V2-04 Backflow waterworks anomaly
R59 Linux 201/201, 72,780 assets, 28 silent decodes and stage PASS; Windows/survey in progress at inspection. R60 adds a private stationary observation, three staggered reverse-flow particle arcs, live 3/1 water-level gate, loaded clear volume, typed notebook result and cancellation. No fluid or terrain writes. R60 CI and human quality pending; existing natural-generation defects not waived. [R60](work/V2-04-R60.md).

## 61. 2026-12-07 V2-04 woodland following footsteps
R59 Windows 201/201, survey 360 candidates/45 starts/41 signatures, waterworks 3/3, new postal birch-log obstruction plus old depot/excavation failures. R60 Linux/Windows 201/201, 72,802 assets and 28 silent decodes, stage PASS; survey incomplete at inspection. R61 adds notebook-independent dusk woodland movement/stop trigger, loaded tree-gap gate, private footstep sequence and finite moving silhouette, tests and opt-out. No world writes or new generation rules. CI and actual encounter frequency/client/human quality pending. [R61](work/V2-04-R61.md).

## 62. 2026-12-07 V2-04 Thicket physical woodland threat
R61 Linux/Windows 202/202, 72,814 assets and 28 silent decodes, stage PASS; R60 survey 360 candidates/45 starts/42 signatures, three depot failures and excavation blockage. R62 adds an independent physical woodland pursuer armed by completed Forest Echo, quiet crouching and sight-loss evasion, bounded navigation and single warned strike, 21-bone original model/atlas/four animations and tests. No terrain, canonical actor or release changes. Integrated CI and connected human/client combat pending. [R62](work/V2-04-R62.md).

## 63. 2026-12-07 V2-04 Thicket audio and woodland escape record
R62 Linux/Windows 204/204, 72,924 assets, 28 silent decodes, stage PASS; natural survey FAIL. R63 adds three original dedicated audio cues (silent synthesis PASS, integrated hash/decode pending), bounded optional quiet/cover escape observation with typed notebook evidence. No world changes or canonical cause. CI and actual client/human quality pending. [R63](work/V2-04-R63.md).

## 64. 2026-12-07 V2-04 Familiar Threshold
R63 Linux/Windows 205/205, 72,952 assets/31 silent decodes, stage PASS; survey incomplete at inspection, seed81057 old depot failure. R64 adds a nonhostile private doorway sound sequence after two sampled departures/returns to a sheltered actual respawn bed. Strict loaded closed-door checks, cancellation, shared exclusion, session-local retry and no physical home or inventory changes. Current CI and human experience pending. [R64](work/V2-04-R64.md).

## 65. 2026-12-07 V2-04 Displaced doorway
R64 Linux/Windows 206/206, 72,964 assets/31 silent decodes, stage PASS. R63 survey 360 candidates/45 starts/42 signatures; previous defects remain. R65 adds a nonhostile follow-up after R64 and a fresh return to the same sheltered respawn bed/door. Private displaced real door model, bounded loaded space, cancellation and optional typed notebook evidence. B_DISPLACED_HOME_DOOR PARTIAL, historical interpretation unresolved. CI and actual client/human quality pending. [R65](work/V2-04-R65.md).

## 66. 2026-12-07 V2-04 Opening gate recollection
R65 Linux/Windows 207/207, 72,983 assets/31 silent decodes, stage PASS. R64 survey 360 candidates/45 starts/41 signatures, additional depot failure seed1482 region2,0; strict gates retained. R66 adds optional same-archive opening recollection, private nine-bar gate presentation and source-bound evidence, optional home comparison, B_OPENING_GATE_GAP PARTIAL. No historical cause or world changes. CI and human quality pending. [R66](work/V2-04-R66.md).

## 67. 2026-12-07 V2-04 Fixed wall trace
R66 Linux/Windows 208/208, 73,004 assets/31 silent decodes, stage PASS. R65/R66 surveys 360 candidates/45 starts/42 signatures each; prior depot/excavation defects persist, R64 additional failure not reproduced. R67 adds fixed silent Shadow Mystery clue in lit sealed empty annex booth, deliberate record recheck, sustained first-person view direction, finite wall-plane proxy and optional typed same-site record. No random selection, hostile actor, canonical cause or world writes. B_EMPTY_BOOTH_WALL_TRACE PARTIAL. CI and actual client/human quality pending. [R67](work/V2-04-R67.md).

## 68. 2026-12-07 V2-04 V-07 blocked viewpoint
R67 Linux/Windows 209/209, 73,007 assets/31 silent decodes, stage PASS; survey 360 candidates/45 starts/42 signatures, prior defects remain. R68 adds independent V-07 fixed record plates in weather station v2, current roof/ceiling comparison and source-bound optional observation; v1 unchanged. No historical camera claim, randomized event, threat or world writes. B_V07_BLOCKED_VIEWPOINT PARTIAL. Integrated CI, actual discovery/interaction and human quality pending. [R68](work/V2-04-R68.md).

## 69. 2026-12-07 V2-04 Two viewpoints
R68 Linux/Windows 210/210, 76,079 assets/31 silent decodes, stage PASS; survey 360 candidates/45 starts/42 signatures, ordinary weather signatures 10/10, specific V-07 natural checks not measured. R69 adds optional cross-check of distinct completed R67/R68 sources through live loaded booth and roof rechecks, exact-source typed notes, source reset and bounded epistemic conclusion. Both foreshadows remain PARTIAL. No world writes, hidden clue count or common historical cause. Integrated CI and connected human investigation pending. [R69](work/V2-04-R69.md).

## 70. 2026-12-07 V2-04 K-04 communal kitchen
R69 initial compile FAIL corrected by F01; Linux 212/212, 76,099 assets/31 silent decodes, stage PASS, Windows/survey in progress at inspection. R70 adds independent 15x9x15 communal kitchen with 12 seats, ordinary breakfast and D4 interrupted distribution records, physical counter/furniture comparison, source-local notebook, protected generation and 396-candidate survey. Five unaccounted portions, not five missing residents. B_K04_UNACCOUNTED_PORTIONS PARTIAL. CI, actual discovery and human quality pending. [R70](work/V2-04-R70.md).

## 71. 2026-12-07 V2-04 Interrupted supper
R69-F01 Windows 212/212, survey 360/45/42. R70 Linux/Windows build PASS but one stale discovery count regression FAIL; corrected on PR75 F01 and carried into R71, no skip. R70 80,390 assets/31 silent decodes and stage PASS, survey in progress. R71 adds private twelve-place tabletop presentation, spatial cue interruption, bounded cleanup and typed same-site receipt after K-04 comparison. No physical changes or historical cause. Existing foreshadow reinforced, PARTIAL. CI, actual client/human quality pending. [R71](work/V2-04-R71.md).

## 72. 2026-12-07 V2-04 E-02 muster point
R70-F01/R71 Linux/Windows 213/213 each; R71 80,411 assets/31 decodes, stage PASS. R70/R71 surveys fail stale completion count (raw R71 396/53/50, kitchen8/8), corrected on original branches and carried into R72 without relaxing parser. Prior depot/excavation defects remain. R72 new rectangular 13x8x15 muster facility, three E2 records, two physical threshold rechecks and optional distinct K-04 comparison. Three unmatched admissions, not missing persons; no shared date. Survey 432 candidates. B_E02_UNMATCHED_DEPARTURES PARTIAL. CI and actual client/human quality pending. [R72](work/V2-04-R72.md).
