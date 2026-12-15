# Pomkots Mechs — MC 26.3 업그레이드 회귀 테스트

1.20.1 → 26.3 버전업 전에 **현재 모든 기능**을 목록화하고, 버전업 후 같은 기준으로 확인하기 위한 테스트 케이스 모음이다.

- 기준 코드: 브랜치 `1.20.1` (upstream `grc-mcs/pomkots-mechs`, 커밋 `d3b3f76` "フライトモード基本")
- 기준 버전: mod 0.0.1-alpha.8 / MC 1.20.1 / Architectury (Fabric 0.16.5 + Fabric API 0.92.2, Forge 47.3.3) / Architectury API 9.2.14 / GeckoLib 4.4.9 / Cloth Config 11.1.118 / ModMenu 7.2.2 / Java 17
- 작성 방식: 소스 전체(Java 약 11.2만 줄 + 리소스)를 읽고 작성. **기대 결과는 코드 분석 기반**이며 1.20.1 실기 확인은 아직 하지 않았다. 가능하면 업그레이드 전에 1.20.1에서 스모크 세트만이라도 한 번 돌려 기준선을 확정하는 것을 권장한다.

## 구성

| 파일 | ID | 영역 | 주요 내용 | 케이스 | 🔴 |
|---|---|---|---|---:|---:|
| [01-platform.md](01-platform.md) | A-xx | 플랫폼·등록·공통 인프라 | 빌드/기동, 레지스트리 전수, 설정, 데이터팩, 명령어, Forge 전용(월드 프리셋·LostCities), mixin 25종, data 리소스 | 91 | 53 |
| [02-vehicles.md](02-vehicles.md) | V-xx | 플레이어 기체 | 소환/탑승, 이동·비행·GERWALK, 기체별 무장, PMVC01 커스텀 기체, 록온·스캔, HUD·카메라, 키 입력, 멀티 동기화 | 120 | 54 |
| [03-customization.md](03-customization.md) | I-xx | 커스터마이징·아이템·블록·경제 | 파츠·무기 27종·회로, 파츠/메카 작업대, 회수기, 상인, 파일럿 설정, 데이터패드·레이더, 캡슐, 레시피 | 108 | 37 |
| [04-combat.md](04-combat.md) | E-xx | 적·전투 | 보스 PMB01~08/99·레거시, 소형 몹 PMS01~10/PMSS, 드롭쉽, 터렛, 투사체, AI 파일럿, 파티클 | 105 | 21 |
| [05-mission-arena.md](05-mission-arena.md) | MS-xx | 미션·아레나·이벤트·월드 시스템 | 미션, 라디오, 컷씬, 레이드, 보물 큐브, 기믹 블록, 엘리베이터, 아레나, 스캔, 마이그레이션, BGM | 87 | 58 |
| **합계** | | | | **511** | **223** |

각 파일 끝에는 두 부록이 있다.
- **기준선 메모**: 현재 코드에서 버그로 보이지만 "현재 동작"인 것들(파일:라인 근거). 업그레이드 후 같은 동작이면 통과, 고쳐졌다면 ⚠️로 기록.
- **업그레이드 고위험 포인트**: 26.x 이전 시 깨질 가능성이 큰 코드 위치와 이유.

## 범례

- 위험도: 🔴 1.20.1→26.x 사이 크게 바뀐 API에 의존(렌더링, GUI, mixin, 아이템 NBT→데이터 컴포넌트, 네트워킹, 키 입력, 데이터팩 JSON/폴더명, SavedData, hurt 시그니처 등) / 🟡 일부 영향 가능 / 🟢 순수 로직
- 결과 기록: 통과하면 `- [x]`로 체크. 실패는 체크하지 말고 항목 아래에 `  - ❌ 결과: …`(증상, 로그 위치), 의도적으로 바뀐 동작은 `  - ⚠️ 변경: …`, 해당 없음은 `  - ➖ …`를 덧붙인다. 결과 기록도 커밋해서 이력으로 남긴다.
- ID는 파일 안에서 연속 번호. 영역 간 일부 항목(코어스톤, 캡슐, 키카드 등)은 관점이 달라 중복될 수 있다.

## 테스트 환경

1. **싱글 클라이언트**: 크리에이티브 슈퍼플랫 월드(치트 허용), `/gamerule doMobSpawning false`, `/gamerule doDaylightCycle false`. 적 AI/타겟팅 테스트는 서바이벌로 전환(일부 goal이 크리에이티브 플레이어를 제외).
2. **전용 서버 + 클라이언트 2개**: 탑승·애니메이션·패킷 동기화, 아레나 PvP, 2인승(PMV03P) 확인용. 공용 엔티티 코드가 클라이언트 전용 클래스를 참조하는 곳이 있어 전용 서버 기동 자체가 중요한 테스트다(A-04, V-120).
3. **로더**: Fabric과 Forge 계열(26.3에서 유지할 로더 결정 후) 각각 최소 스모크 세트.
4. 로그 확인: `logs/latest.log`에서 `pomkotsmechs` ERROR, `Mixin apply failed` / `InvalidInjectionException`, 누락 텍스처/모델/사운드 경고.
5. 블록 파괴 테스트 전에는 월드 백업(설정 `enableEntityBlockDestruction` 등).

### 저장소에 없는 외부 파일 (테스트 전 준비 필요)

| 항목 | 상태 | 영향받는 테스트 |
|---|---|---|
| 효과음 `assets/pomkotsmechs/sounds/*.ogg`, BGM `sounds/bgm/*.ogg`/`*.dat`(암호화) | `.gitignore`로 제외 — `sounds.json`에 등록된 73종 전부 파일 없음 | 모든 사운드 확인 항목, A-19, A-84, MS-19, MS-87 |
| `forge/libs/` (geckolib-forge-1.20.1-4.4.9-deobf.jar, lostcities-1.20-7.4.11.jar) | 제외 | Forge 빌드 전체 |
| LostCities 프로필 `00_pomkots_world` | 없음(외부 제공 전제) | A-59~A-61 |
| 미션 정의가 참조하는 일부 미션 ID·루트 테이블 (`chest.json`) | 없음 | MS-51 등 |

## 스모크 세트 (빠른 1차 확인, 약 40개)

업그레이드 직후 아래를 먼저 통과시킨 뒤 전체 목록으로 넘어간다.

- 기동/등록: A-01, A-02, A-04, A-07, A-09, A-10, A-13, A-15, A-20, A-21, A-86, A-87, A-88
- 기체: V-01, V-05, V-12, V-14, V-16, V-17, V-20, V-21, V-22, V-30, V-61, V-73, V-90, V-91, V-104, V-113, V-119, V-120
- 커스터마이징: I-50, I-58, I-95, I-107
- 전투: E-01, E-02, E-17, E-19, E-104
- 미션/아레나: MS-05, MS-45, MS-61, MS-71

## 업그레이드 고위험 영역 요약 (전 영역 공통)

| 영역 | 내용 | 관련 테스트 |
|---|---|---|
| Mixin | `defaultRequire=1`이라 하나만 실패해도 기동 불가. 특히 `TurnToLockonTarget`(MouseHandler 지역변수 캡처), `GuiMixin`, `CameraMixin`, `BotDriverRenderer`, `LivingEntityMixin` | A-70~A-85 |
| 렌더링 | Tesselator/BufferBuilder/RenderSystem 직접 그리기(월드 내 HP 바·레티클·레이저·스캔·마커), GeckoLib 4→5 렌더러, 엔티티 렌더 상태 구조 변경 | V-16, V-49, V-76, V-115, E-19, E-85, E-92, MS-22, MS-30 |
| GUI | 메카 작업대(2188줄)·파츠 작업대·아레나·데이터패드 등 Screen/Menu, GuiGraphics | I-48~I-90, MS-66~MS-80 |
| 아이템 데이터 | NBT(getOrCreateTag) → 데이터 컴포넌트: 파츠 레벨, 회로, 캡슐에 저장된 기체, 코어스톤 사용 플래그, 키카드/레이더, 틴트. 기존 월드 아이템 변환 확인 필요 | V-01, V-07~V-09, I-02, I-36, I-95 |
| 네트워킹 | C2S 24종 + S2C 16종이 문자열 ID + FriendlyByteBuf → CustomPacketPayload로 재작성. 일부 핸들러는 메인 스레드 큐잉 없음 | A-22, A-23, V-119 |
| 입력·탑승 | `player.input.up/down/…`, 서버측 `xxa/zza` 기반 탑승 이동, KeyMapping 카테고리 | V-20, V-117, V-118 |
| 데이터팩 | 폴더명 단수화(recipes→recipe, loot_tables→loot_table, advancements→advancement, tags/blocks→tags/block, tags/entity_types→tags/entity_type) 및 레시피 JSON 포맷 변경. 누락 시 **조용히** 레시피·드롭·발전과제가 사라짐 | A-86~A-88, A-65, E-21, E-30, MS-45 |
| 데미지 | `hurt` → `hurtServer` 분리. 보스는 히트박스 경유로만 피해, 탑승자 무적 | V-14, E-17, E-29 |
| 저장 | SavedData(메크 위치·미션·아레나), 블록엔티티 NBT 설정값 | A-67, MS-13, MS-77 |
| 로더 | Forge 전용 기능(월드 프리셋, LostCities). 26.3에서 Forge/NeoForge·Architectury·LostCities·Leawind Third Person 지원 여부 확인 필요 | A-02, A-59~A-64 |
