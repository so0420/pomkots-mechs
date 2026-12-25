# 01. 플랫폼·등록·공통 인프라 (A-xx)

> 기준: 브랜치 `1.20.1` (커밋 `d3b3f76`, mod 0.0.1-alpha.8, MC 1.20.1). 범례와 결과 기록 방법은 [README](README.md) 참고.
> 기대 결과는 **코드 분석 기반**이며 1.20.1 실기 확인 전이다. 이 파일 끝의 "기준선 메모"는 현재 코드의 버그성 동작으로, 업그레이드 후 회귀로 오인하지 말 것.

> 대상: `PomkotsMechs.java`, `PomkotsMechsClient.java`, `fabric/`, `forge/`, `config/`, `command/`, `compat/`, `tags/`, `save/`, `survival/`, `sounds/bgm/`, `util/`, `mixin/`(31파일), `data/pomkotsmechs/**`, lang, mixins json, fabric.mod.json, mods.toml.
> 공통 준비: 크리에이티브 월드(치트 ON), F3+H(고급 툴팁)로 ID 확인. 로그는 `logs/latest.log`. 명령 예시의 ID는 코드에서 확인한 실제 레지스트리 ID.
> 버전 정보: mod_version `0.0.1-alpha.8`, MC 1.20.1, Fabric Loader 0.16.5 / Fabric API 0.92.2, Forge 47.3.3, Architectury 9.2.14, GeckoLib 4.4.9, Cloth Config 11.1.118, ModMenu 7.2.2, Java 17.

## A-1 빌드 · 구동 스모크

### 빌드/기동
- [ ] **A-01 Fabric 클라이언트 기동** 🔴
  - 준비: mods 폴더에 pomkotsmechs-fabric, fabric-api, architectury(>=9.2.14), geckolib(>=4.4.9), cloth-config(>=11.1.118), leawind_third_person(>=2.1.0), (선택) modmenu.
  - 절차: 게임 실행 → 타이틀 → 새 크리에이티브 월드 생성 → 진입.
  - 기대: 크래시/Mixin 적용 실패 없음. 로그에 `Data Pack loaded`, `External definitions loaded from .../config/pomkotsmechs: 1 missions, 1 cutscenes, 1 radio messages`, `Loaded 47 circuit skills. Failed registrations: 0` 출력.
- [ ] **A-02 Forge 클라이언트 기동** 🔴
  - 준비: pomkotsmechs-forge + architectury-forge, geckolib-forge, cloth_config, leawind_third_person(필수, CLIENT). (선택) gbf>=1.0.1, lostcities.
  - 절차: 실행 → 월드 생성/진입. 로그 확인.
  - 기대: `pomkots.forge.mixins.json`, `pomkotsmechs.mixins.json` 모두 로드. lostcities 설치 시 `MIXIN CreateWorldScreen LOADED`, `Lost Cities is loaded. enabled specific sound system` 로그. 미설치 시 CreateWorldScreenMixin은 플러그인에 의해 스킵되고 크래시 없음.
  - ➖ 범위 제외: 26.3은 Fabric 전용으로 이식한다(2026-12-16 결정).
- [ ] **A-03 필수 의존성 누락 시 거부** 🟡
  - 절차: leawind_third_person(또는 cloth-config/geckolib/architectury)만 빼고 실행 (Fabric/Forge 각각).
  - 기대: 로더가 "missing dependency" 화면을 띄우고 기동 중단 (fabric.mod.json `depends`, mods.toml `mandatory=true`). Fabric의 `minecraft: ~1.20.1`, Forge의 `minecraft [1.20.1,)` 범위 확인.
  - ⚠️ 26.3: leawind_third_person은 의존성에서 빠진다(A-64). 26.3에서는 leawind를 뺀 상태로 기동해야 하고, 나머지 필수 의존성 누락만 거부되어야 한다.
- [ ] **A-04 전용 서버 기동 (Fabric/Forge)** 🔴
  - 절차: 각 로더 전용 서버에 모드와 의존성을 설치한 뒤 기동하고 `stop`으로 종료한다. Forge는 leawind가 mods.toml에서 CLIENT 전용이라 빼도 되지만, Fabric은 fabric.mod.json `depends`에 `leawind_third_person`이 환경 구분 없이 들어 있으므로 서버에도 설치한다(modmenu만 제외). Fabric 서버가 leawind 때문에 기동하지 않으면 1.20.1에서 먼저 실측해 기록한다.
  - 기대: 클라이언트 클래스 로딩 크래시 없음(Forge `ClientModEvents`/`ClientForgeEvents`는 Dist.CLIENT). `Data Pack loaded` 로그. 종료 시 MissionManager onServerStopping 예외 없음.
  - ➖ Forge 전용 서버 부분은 범위 제외(Fabric 전용).
- [ ] **A-05 전용 서버 접속 시 데이터팩 동기화(udp)** 🔴
  - 절차: A-04 서버에 클라이언트 접속 → 파츠 아이템(예: `/give @s pomkotsmechs:altairbody`) 툴팁 확인.
  - 기대: 접속 시 서버가 `pomkotsmechs:udp`(Java 직렬화된 PomkotsDataPack)를 보내 클라이언트 툴팁의 무게/내구도 등이 parts.json 값으로 표시. 로그에 `Failed to recieve datapack to client` 없음.
- [ ] **A-06 모드 목록 표시** 🟡
  - 절차: Fabric: ModMenu "Mods" 화면 / Forge: 타이틀 "Mods" 화면에서 Pomkots Mechs 선택.
  - 기대: 이름 "Pomkots Mechs", 설명 "Add massive mechs to your world!", 작성자 grc_mcs, 아이콘(`assets/pomkotsmechs/icon.png`), 라이선스 ARR, 버전 0.0.1-alpha.8. Fabric은 homepage/sources 링크(GitHub) 표시.
- [ ] **A-07 설정 화면 열기(Cloth Config)** 🔴
  - 절차: Fabric: ModMenu → Pomkots Mechs → 설정 버튼 / Forge: Mods → Pomkots Mechs → Config 버튼.
  - 기대: 제목 "Pomkots Mechs", 항목 13개(enableEntityBlockDestruction, enablePlayerVehicleBlockDestruction, nonDestructiveBlocks, nonDropBlocks, enableHudHealthBar, consumeBlocksWhenPlacing, dropItemsWhenDestroyBlock, enablePartsLevelCompatibility, debugModeEnabled, forceThirdPersonViewWhenRidingMech, targetLock 3종). survivalModeEnabled / flightControlType / missionMaxForcedChunks* 는 `@Gui.Excluded`라 표시 안 됨.
- [ ] **A-08 설정 저장/영속** 🟡
  - 절차: A-07에서 값 하나 변경 → Save → 게임 재시작 → 다시 열기. `config/pomkotsmechs.json` 확인.
  - 기대: JSON에 변경값 저장(Gson), 재시작 후 유지. 저장 시 save listener가 `Utils.updateDestConfig/updateDropConfig` 호출(예외 시 로그 `Failed to save setting.`).
- [ ] **A-09 월드 저장/재접속 스모크** 🟡
  - 절차: 메크 소환·탑승 등 간단 플레이 후 "저장 후 나가기" → 재진입.
  - 기대: 로드 오류/엔티티 소실 없음. `world/data/pomkotsmechsSaveData.dat`(메크가 청크 언로드된 적이 있을 때 생성) 정상 읽기.

## A-2 레지스트리 전수 (PomkotsMechs.java / PomkotsMechsClient.java)

- [ ] **A-10 엔티티 102종 등록 + 렌더러 매핑** 🔴
  - 준비: 평지 크리에이티브. 아래 표의 ID를 `/summon pomkotsmechs:<id> ~ ~ ~5`로 하나씩 소환(보스·투사체는 빈 공간에서, 필요 시 `/kill @e[type=pomkotsmechs:<id>]`).
  - 절차: 소환 → 렌더링 확인 → F3+B로 히트박스 크기 확인.
  - 기대: 102종 모두 레지스트리에 존재(명령 자동완성), 모든 타입에 렌더러 등록(누락 0)으로 소환 시 크래시 없음. 히트박스 크기 예: pmvc01 4×5.5, pmv03 4×10, pmb05/pmb06 3×24, kujira 30×30, rocklarge 15×15, earthbreak 60×4.
- [ ] **A-11 스폰알 21종** 🔴
  - 준비: 탭 "Pomkots Mechs (Spawn Items)" 또는 `/give @s pomkotsmechs:pms01_spawn_egg` 등.
  - 절차: 땅에 우클릭.
  - 기대: pmb01~pmb08(+pmb01mk2) 9종(색 0x111111/0xFF0000), pms01~pms10 10종(0x111111/0x555555)이 해당 엔티티 소환. `mech_pilot_spawn_egg`, `arena_receptionist_spawn_egg`는 탭에 없고 /give로만 획득(주석 처리, PomkotsMechs.java:893-894).
- [ ] **A-12 자연 스폰 없음 확인** 🟢
  - 절차: 서바이벌 월드에서 밤/낮 수 일 경과(`/time add 24000` 반복) 후 `/execute if entity @e[type=#pomkotsmechs:pms_series]`.
  - 기대: 자연 스폰 0. PMS01~05에 SpawnPlacements(ON_GROUND, MOTION_BLOCKING_NO_LEAVES)만 등록되어 있고 바이옴 스폰 등록이 없음.
- [ ] **A-13 블록 25종 + 블록아이템** 🔴
  - 절차: 아래 블록 표의 각 ID를 `/setblock ~ ~ ~2 pomkotsmechs:<block_id>` 및 `/give @s pomkotsmechs:<item_id>` 후 설치.
  - 기대: 모델/텍스처 누락(보라·검정) 없음, 설치·파괴 크래시 없음. place_holder는 A-24 게임룰 조건 참조.
- [ ] **A-14 블록엔티티 23종 + BER** 🔴
  - 절차: BE를 가진 블록 설치 후 `/data get block ~ ~ ~2`.
  - 기대: NBT 조회 성공(exchange, cask 외 23종이 BE 보유). pomkotscube(일반/yellow/red/purple), personal_pomkots_cube, pomkotslever는 BlockEntityRenderer(GeckoLib)로 애니메이션 렌더. Fabric은 PomkotsMechsClient, Forge는 ClientModEvents(FMLClientSetup)에서 등록 → 양 로더 동일 표시.
- [ ] **A-15 아이템 245종** 🔴
  - 절차: 아래 아이템 표의 각 ID `/give @s pomkotsmechs:<id>` (슬래시 포함 ID: `materials/heavy_mech_armor_shard`, `circuits/circuit`).
  - 기대: 모두 지급·아이콘 표시(GeckoLib 아이템 렌더러 포함: 파츠·carton·armor). 스택 크기: 파츠/툴/키카드/레이더/데이터패드/personal cube/flavor 1, 블록·재료 64.
- [ ] **A-16 크리에이티브 탭 6개** 🟡
  - 절차: 크리에이티브 인벤토리 탭 순회.
  - 기대: (1) "Pomkots Mechs (Blocks/Items)" 아이콘 datapad – mechworkbench, wrench, spanner, mech_capsule2, personal cube, 방어구 8, carton (2) "(Spawn Items)" 아이콘 mech_capsule – 프리셋 캡슐 26종(Rusty/Deneb/Altair/Vega/Sirius/Aldebaran/Muknvali, Pmb01Mk2~Pmb99, Pms01~Pms10), corestone 6, 스폰알 19, turret01 (3) "(Parts)" 아이콘 altairbody – 몸체 28, 제너레이터 3, 부스터 3, 확장 9, 회로(희귀도별) (4) "(Weapons/Consumables)" 아이콘 shakuji – 무기 26, 탄창 7, pellet, repairkit (5) "(Materials)" 아이콘 p_titanium_ingot – 재료·설계도 41·quest_sheet 20 (6) "(Experimental)" 아이콘 world_log_fragment. 어느 탭에도 없음: exchange, cask, gassan, sold, mech_pilot/arena_receptionist 스폰알.
- [ ] **A-17 아이템 색 틴트(ColorHandler)** 🔴
  - 절차: Spawn Items 탭의 Rusty/Deneb/Altair 캡슐, `mech_capsule2`(빈 것/메크 저장한 것), Parts 탭의 회로(희귀도별) 아이콘 관찰.
  - 기대: mech_capsule tint0=PrimaryColor, tint1=SecondaryColor NBT(예: Deneb 0xADADAD/0x0015FF, Pmb 계열 0x3B3B3B/0xFF0000, Pms 계열 0x3B3B3B/0xFFEF02). mech_capsule2 tint0 0xADADAD, tint1은 저장 시 0x7DFF70(녹색)·빈 경우 흰색. 회로 tint0=희귀도 색.
- [ ] **A-18 파티클 16종** 🔴
  - 절차: `/particle pomkotsmechs:<id> ~ ~2 ~ 0.5 0.5 0.5 0.05 20` — id: fire, missilesmoke, explosioncore, spark, spark_orange, spark_red, electric_spark, sparkb, magazine, magazine_right, magazine_left, dust, dust_heavy, water_splash, water_wake. muzzle_flash는 무기 발사로 확인.
  - 기대: 각 Provider로 렌더(spark 3종은 SparkParticle 공유, magazine 좌/우 별도 Provider, water_wake는 WaterSplash.WakeProvider). electric_spark·water_splash는 alwaysShow(true) 타입이라 원거리에서도 표시.
- [ ] **A-19 사운드 이벤트 74종** 🟡
  - 절차: `/playsound pomkotsmechs:<id> master @s` — 효과음 se_* 67종(se_booster, se_bossdown, se_earthbreak … se_panel_open/close) + BGM 7종(title, opening, ruin_city, ruin_scattered, battle_boss, battle_raid, field_a).
  - 기대: 효과음 재생. 고정 범위: se_tomahawk_impact 100블록, se_elevator 128, se_scan1 128(그 외 가변). BGM은 `assets/pomkotsmechs/sounds/bgm/*.dat`(암호화, 저장소에는 .gitignore로 제외)가 있을 때만 재생되며, ruin_city/ruin_scattered는 바닐라 곡도 후보.
- [ ] **A-20 메뉴 10종 ↔ 스크린** 🔴
  - 절차: 각 메뉴를 여는 동작 수행 — mechworkbench/partsworkbench/mechsalvager 블록 우클릭, pomkots_radar·pomkots_datapad 사용, 메크 트레이더(`/summon pomkotsmechs:mech_trader`)·파일럿 구성(pilot_configurator_item), 아레나 접수원 우클릭, 아레나 결과.
  - 기대: 10개 MenuType(mechworkbench_gui, partsworkbench_gui, mechsalvager_gui, pomkots_radar_gui, mech_trader_gui, pilot_config_gui, pomkots_datapad_gui, pomkots_datapad_keycard_gui, arena_receptionist[extended], arena_result_menu[extended])이 각 Screen으로 열림. Fabric/Forge 모두 동일(Forge는 ClientModEvents에서 등록). 세부 GUI 동작은 GUI 담당 섹션.
- [ ] **A-21 키바인딩 13개 + 바닐라 키 매핑** 🔴
  - 절차: 옵션 → 조작 → 카테고리 "Pomkots-Bots"(한국어: "폼코츠 메카") 확인. Pmvc01 탑승 후 각 키 입력.
  - 기대: 12개 기본키 evasion=L, jump=B, weapon_arm_r=우클릭, weapon_arm_l=좌클릭, weapon_shld_r=E, weapon_shld_l=Q, lock=가운데 버튼, mode=Y, ext1=F, ext2=G, reload=R, repair=쉼표(,) (2026-12-25 변경)와 기체 메뉴 mech_menu=I (2026-12-26 추가)로 13개. 키 이름은 en/ja/ko 언어 파일에 번역이 있다(2026-12-26 추가). mech_menu는 탑승 중 화면이 닫혀 있을 때만 기체 메뉴를 열고, 도보 중에는 아무 일도 하지 않는다. 탑승 중 WASD→이동 비트, 좌클릭→ARM_L, 우클릭→ARM_R, 점프→JUMP, 달리기→EVASION. LOCK/MODE는 consumeClick(1회성), 나머지는 누르는 동안. 상태가 바뀔 때만 `kpm` 전송.
- [ ] **A-22 C2S 패킷 수신기 24종** 🔴
  - 절차: 아래 C2S 표의 "유발 동작"을 수행.
  - 기대: 서버 측 효과 발생, 서버 로그에 디코드 예외 없음. 메뉴 종속 패킷은 해당 메뉴가 열려 있을 때만 반영.
- [ ] **A-23 S2C 패킷 수신기 16종** 🔴
  - 절차: 아래 S2C 표의 유발 조건 수행(대부분 /pomkots:radio, /pomkots:mission, /pomkots:cutscene, 아레나, 보스 스턴으로 유발 가능).
  - 기대: 클라이언트 연출(HUD/카메라/페이드/BGM/스파크) 발생, 로그 예외 없음.
- [ ] **A-24 게임룰 pomkotsmechs:map_edit_mode (1.20.1: pomkotsmechsMapEditMode)** 🔴
  - 절차: `/gamerule pomkotsmechs:map_edit_mode`(1.20.1: `pomkotsmechsMapEditMode`)(기본 false) → `/setblock ~ ~ ~2 pomkotsmechs:place_holder` → `/gamerule pomkotsmechs:map_edit_mode true`(1.20.1: `pomkotsmechsMapEditMode`) 후 다시 설치.
  - 기대: false면 place_holder가 다음 서버 틱에 즉시 제거, true면 유지. (Utils.isMapEditingMode는 서버 없는 레벨에서 항상 true)
- [ ] **A-25 엔티티 속성 등록** 🟡
  - 절차: `/summon pomkotsmechs:pmb08`, `/attribute @e[type=pomkotsmechs:pmb08,limit=1,sort=nearest] minecraft:generic.max_health get`; pms10, karan 동일하게.
  - 기대: 속성 조회 성공(없으면 소환 시 크래시). pmb08은 Pmb07, pms10은 Pms09, karan은 MechPilot, hitbox2는 HitBoxEntity, elevator_large/middle은 GenericElevator의 속성 팩토리를 사용(현재 동작).

#### 표 A-T1 엔티티 (102)
| 분류 | 레지스트리 ID (pomkotsmechs:) | 획득/소환 |
|---|---|---|
| 탑승 차량 (CREATURE) | pmv01, pmv01b, pmv02, pmv03, pmv03p, pmvc01, pmvt01 | corestone_pmv01/pmv01b/pmv02/pmv03 사용(1회), corestone_pmvc01 사용, mech_capsule(프리셋) 투척, mech_capsule2; pmv03p·pmvt01은 /summon |
| 소형 적 | pmss01~03, pms01~pms10 | pms*: 스폰알, pmss*: /summon·레이드 |
| 캐리어 | pmc01, pmc02 | /summon·레이드 |
| 보스 | pmb01, pmb01mk2, pmb02~pmb08, pmb99 | pmb01~08: 스폰알, pmb99: /summon |
| 터렛 | pmt01~pmt04 | pmt01: turret01 아이템, 나머지 /summon |
| NPC | mech_trader, mech_pilot, karan, arena_receptionist | mech_pilot/arena_receptionist 스폰알(/give), 나머지 /summon |
| 투사체 | bullet, bulletmiddle, grenade, grenadelarge, missilegeneric, missilegenericlarge, missilesplitting, missilevertical, missilehorizontal, missileenemy, missileenemylarge, missilepod, blockprojectile, blockmass, present, rocksmall, rocklarge, needle, small_mob_hitbox, giant_tomahawk, mine, bulletrifle, bulletmachine, bulletmachinelarge, bulletgrenade, bulletgrenadelarge, bulletbeam, mech_capsule_projectile, reusable_laser | 무기/보스 공격으로 생성(/summon 가능) |
| 이펙트 | explosion, earthbreak, earthbreak2, earthraise, exploadslash, wave_h, kujira, plate, alert, alertred, bossbox, scan_pulse | 보스 패턴/스캔으로 생성 |
| 인프라 | playerdummy, elevator, generic_elevator, elevator_middle, elevator_large, gate_horizontal, arena_camera, cutscene_camera, hitbox1, hitbox2, hitbox_pmb02, hitbox_pmb03, hitbox_pmb06, hitbox_pmb08, raid_controller, raid_objective, defense_shelter, transport_ship, block_placement_preview, placement_preview, mission_marker(noSave) | 각 기능에서 자동 생성 |

#### 표 A-T2 블록 (25) / 블록엔티티 (23)
| 블록 ID | 블록아이템 ID | BE ID |
|---|---|---|
| mechworkbench / partsworkbench / mechsalvager | mechworkbench_block_item / partsworkbench_block_item / mechsalvager_block_item | mechworkbenchentity / partsworkbenchentity / mechsalvagerentity |
| corestone | corestone_block_item | corestoneblockentity |
| pomkotscube, _yellow, _red, _purple | 동일 ID | pomkotscubeentity(_yellow/_red/_purple) |
| personal_pomkots_cube | personal_pomkots_cube | personal_pomkots_cube_entity |
| pomkotslever | pomkotslever | pomkotsleverentity |
| exchange, cask | exchange, cask | (없음) |
| structure_spawner, entity_spawner, custom_spawner, command_executor, place_holder | 동일 ID | *_entity / place_holder_block_entity |
| arena_controller, arena_gate, arena_battlefield_anchor, arena_teleport_block | arena_controller, arena_gate, arena_battlefield_anchor, **arena_teleport** | arena_controller_entity, arena_gate_entity, arena_battlefield_anchor_entity, arena_teleport_block_entity |
| mission_anchor, elevator_controller, gate_horizontal_controller, asset_anchor | 동일 ID | mission_anchor, elevator_controller, gate_horizontal_controller, asset_anchor_block_entity |

#### 표 A-T3 아이템 (245, 블록아이템 25 제외 220)
| 그룹 | ID |
|---|---|
| 도구/장치 | pomkots_wrench, pomkots_spanner, mech_capsule, mech_capsule2, pomkots_radar, pomkots_datapad, keycard, cubekey, cubekeyfragment, cubekey_purple, repairkit, turret01, carton |
| 읽을거리 | world_log_fragment, folklore_compendium, villagers_journal, quest_sheet_01~20 |
| 재료/화폐 | p_titanium_ingot, p_titanium_nugget, large_steel_plate, sold, pom_coin, pom_coin_silver, pom_coin_gold, materials/heavy_mech_{armor_shard, blade_fragment, circuit_board, mgun_fragment, power_cell_debris, carbide_alloy, construction_unit_debris, high_torque_actuator, booster_debris, hover_debris}, materials/pmb01·pmb04·pmb07_core_stone_fragment |
| 파일럿 | pilot_configurator_item, pilot_license_{novice,intermediate,advanced,legend}, pilot_role_{guardian,raider,wingman,gladiator} |
| 몸체 파츠 28 | {rusty, aldebaran, deneb, altair, vega, sirius, muknvali} × {head, body, arm, legs} (예: altairbody) |
| 제너레이터/부스터 | chiba, shiga, saga / haneda, narita, kansai |
| 확장/회로 | circuitsoftlock, circuithardlock, hoverunit, railslider, protosbunit, builderunit, coredrill, gliderunit, flightunit, circuits/circuit |
| 무기 27 | shakuji, shinobazu, senzoku, kasumi, biwa, kawasemi, nosuri, tsubame, mukudori, uguisu, dodo, tenpou, kagenobu, takao, jinba, daigomaru, shoutou, amagi, tsurugi, mitake, kintoki, suwa, kagami, mashu, kutara, gassan, wada |
| 탄창/연료 | magazinerifle, magazinemachinegun, magazinemissile, magazinemissilelarge, magazinegrenade, magazinegatling, magazineshotgun, pellet |
| 방어구 | pomkotsarmor{helmet,chestplate,leggings,boots}, wandererarmor{helmet,chestplate,leggings,boots} |
| 소환 | corestone_pmvc01, corestone_pmv01, corestone_pmv01b, corestone_pmv02, corestone_pmv03, corestone_pmb01(기능 없음), pmb01~08·pmb01mk2·pms01~10·mech_pilot·arena_receptionist `_spawn_egg` |
| 설계도 41 | blue_print_{deneb, altair, vega, sirius, aldebaran, muknvali, chiba, shiga, saga, haneda, narita, kansai, shakuji, shinobazu, senzoku, kasumi, kagami, uguisu, mashu, tsurugi, mitake, kagenobu, takao, jinba, kintoki, amagi, daigomaru, shoutou, wada, biwa, suwa, kawasemi, nosuri, mukudori, tsubame, dodo, proto_super_boost_unit, builder_unit, hover_unit, rail_slider_unit, glider_unit} |

#### 표 A-T4 C2S 패킷 (24, PomkotsMechs.java)
| 채널 (pomkotsmechs:) | 내용 | 유발 동작 / 서버 처리 조건 |
|---|---|---|
| kpm | short 키비트 + byte 비행회피방향 | 탑승 중 키 입력 → PomkotsControllable.setDriverInput |
| map | float×4 무기 조준 피치 | Pmvc01 탑승 중 3틱 간격·0.5° 이상 변화 시 |
| flight_orientation | entityId + 쿼터니언 | Pmvc01 비행모드, 길이² 0.5~1.5만 수용 |
| ls / uls / lh / ulh / lm / ulm / lmc | 소프트·하드·멀티 락온/해제(lmc는 슬롯 지정) | 탑승 중 락온 키(U)·자동 락 |
| radar_select_target | int 인덱스 | 레이더 타깃 선택 화면에서 선택 |
| smm | mech UUID | Mech Salvager 화면에서 소환 |
| mwbcp | containerId, 슬롯, 명령 | Mech Workbench 파츠 교체 |
| ccn / ctx / sgc / rpm / asp | 이름 변경 / 텍스처색 / 키카드 발급 / 수리 / 자동보급 | Mech Workbench 버튼 (rpm·asp만 메뉴 확인) |
| pwt / pwc / pwu | 탭 변경 / 제작 / 강화 | Parts Workbench |
| asm / aspp / arpp | 매치 시작 / 프로필 저장 / 프로필 삭제 | 아레나 접수원 화면 |

#### 표 A-T5 S2C 패킷 (16, PomkotsMechsClient.java)
| 채널 | 효과 | 유발 |
|---|---|---|
| gsf | 화면 페이드(in/keep/out) | 컷신/아레나 |
| radio_start / radio_stop | 무전 HUD 큐잉/정지 | /pomkots:radio |
| mission_objective / mission_presentation / mission_target_markers / mission_effect | 미션 HUD·연출·타깃 마커·사운드/흔들림/경고 오버레이 | /pomkots:mission |
| aros / aroe | 아레나 오프닝 카메라 시작/종료 | 아레나 매치 |
| cutscene_start / cutscene_end | 컷신 카메라 시작/종료(최종 yaw/pitch 복원) | /pomkots:cutscene |
| udp | 데이터팩 동기화 | 접속 시 |
| so | 오프닝(IntroNarrationScreen) 표시 | 서바이벌 모드 접속(A-30) |
| bs | BGM 상태 변경 | ServerBGMTracker |
| electric_spark_emitter | 전기 스파크(150블록 이내 플레이어) | 보스/소형몹 스턴 |
| arr | 아레나 랭킹 갱신 | 아레나 접수원 화면 열린 상태 |

## A-3 공통 이벤트 · 라이프사이클

- [ ] **A-26 사망 시 키카드/레이더 보존** 🔴
  - 준비: `/gamerule keepInventory false`(26.3: `keep_inventory`), `/give @s pomkotsmechs:keycard`, `/give @s pomkotsmechs:pomkots_radar`, `/give @s pomkotsmechs:pomkots_datapad`, 돌 몇 개.
  - 절차: `/kill @s` → 리스폰.
  - 기대: keycard·pomkots_radar는 드롭되지 않고 리스폰 후 인벤토리에 복사되어 존재(PlayerMixin + PLAYER_CLONE). datapad·돌은 바닥에 드롭. 소실 저주 아이템은 삭제.
- [ ] **A-27 BGM 상태 추적(서버→클라)** 🔴
  - 준비: `config/pomkotsmechs.json`에서 `survivalModeEnabled` true(또는 레이드/아레나/미션으로 강제 BGM).
  - 절차: 레이드 시작(`/pomkots:raidstart raid_survival_01 "" ""`) → 종료 대기.
  - 기대: 플레이어별 100틱(5초)마다 상태 재계산, 변화 시에만 `bs` 전송. 강제 상태(BATTLE_RAID/BATTLE_BOSS) 동안 해당 BGM(볼륨 0.5, MUSIC 카테고리)이 페이드로 재생되고 바닐라 음악은 중지. 해제 시 NONE → 페이드아웃 후 바닐라 재개 대기.
- [ ] **A-28 서바이벌 스코어보드 생성** 🟢
  - 준비: `survivalModeEnabled: true`로 저장 후 새 월드.
  - 절차: 진입 후 `/scoreboard objectives list`, `/scoreboard players get @s pomkots.mp`.
  - 기대: objective `pomkots.mp`(표시명 "Main Progress", dummy) 생성, 첫 접속 플레이어 점수 0. false면 생성 안 됨.
- [ ] **A-29 오프닝 내레이션 전송 조건** 🔴
  - 준비: A-28 월드.
  - 절차: 첫 접속 → 나갔다가 재접속 → `/scoreboard players set @s pomkots.mp 1` 후 재접속.
  - 기대: 첫 접속에서는 점수만 0으로 초기화되고 화면 없음. 두 번째 접속부터 점수가 0이면 `so` 패킷으로 IntroNarrationScreen 표시. 점수 ≠0이면 표시 안 됨. (Fabric: PLAYER_JOIN, Forge: PlayerLoggedInEvent에서 처리)
- [ ] **A-30 /reload 시 데이터 재로딩** 🟡
  - 절차: `/reload` 실행 후 로그 확인.
  - 기대: `Data Pack loaded`·`Loaded N circuit skills` 재출력(parts/enemies/raid/chest/trader/fighter/assets/skills 재로드). 외부 정의(미션/컷신/무전)는 재로드되지 않음(initialized 플래그). 전용 서버의 기접속 클라이언트에는 재전송되지 않음(재접속 시 반영).

## A-4 설정 (config/PomkotsConfig, Cloth Config)

- [ ] **A-31 enableEntityBlockDestruction (기본 false)** 🟢
  - 절차: 블록 구조물 옆에서 보스(`pmb02_spawn_egg`) 전투 → 설정 true 저장 후 재시도.
  - 기대: false면 보스/몹/ExplosionEntity가 블록을 부수지 않음, true면 파괴. 플레이어 탑승 차량에는 영향 없음.
- [ ] **A-32 enablePlayerVehicleBlockDestruction (기본 true)** 🟢
  - 절차: `corestone_pmv02`로 pmv02 소환·탑승 후 굴착/근접공격으로 블록 파괴 → false로 저장 후 재시도.
  - 기대: true면 파괴, false면 파괴 안 됨(PomkotsVehicleBase 판정, 서버측).
- [ ] **A-33 nonDestructiveBlocks** 🟡
  - 절차: 값에 `minecraft:glass` 추가 후 Save → 메크로 유리 공격.
  - 기대: 목록 블록은 메크/폭발로 파괴되지 않음(PomkotsUnbreakableBlock 계열도 항상 보호). 잘못된 ID는 무시(AIR).
- [ ] **A-34 dropItemsWhenDestroyBlock(기본 false) + nonDropBlocks** 🟡
  - 절차: drop을 true로 → 메크로 돌·흙·나무 파괴.
  - 기대: false면 드롭 없음. true면 나무는 드롭, 기본 목록(stone, grass_block, dirt, gravel)은 드롭 없음.
- [ ] **A-35 enableHudHealthBar (기본 true)** 🔴
  - 절차: 다른 메크/적 근처에서 체력바 확인 → false 저장.
  - 기대: true면 타 PomkotsVehicle 위 체력바(64블록 내, 자신 탑승기는 제외), false면 숨김. F1(hideGui) 시에도 숨김.
- [ ] **A-36 consumeBlocksWhenPlacing (기본 true)** 🟢
  - 절차: 서바이벌에서 빌더 계열(amagi/shoutou 무기, pmv02 설치) 블록 배치.
  - 기대: true면 인벤토리 블록 소모·부족 시 배치 불가, false면 무소모. 크리에이티브는 항상 무소모.
- [ ] **A-37 enablePartsLevelCompatibility (기본 true)** 🟡
  - 절차: `/give @s pomkotsmechs:altairbody{pomkotsmechsLevel:1}`(26.3 이식 전 형식 확인용: `/give @s pomkotsmechs:altairbody[minecraft:custom_data={pomkotsmechsLevel:1}]`) → 툴팁 레벨 확인 → 설정 false 후 재확인.
  - 기대: true면 레거시 키 `Level`만 읽어 레벨이 최대치로 표시(현재 동작, 기준선 메모 참조), false면 `pomkotsmechsLevel` 값을 표시한다. true 상태에서 툴팁을 본 아이템은 클라이언트 쪽 값이 5로 덮어써졌을 수 있으므로, false로 바꾼 뒤 같은 `/give`로 새로 받은 아이템에서 1이 보이는지 확인하고, 기존 아이템의 표시는 1.20.1에서 먼저 실측해 기록한다.
- [ ] **A-38 debugModeEnabled (기본 false)** 🟢
  - 절차: true 저장 → tenpou 무기 명중 / 빨강 큐브에 cubekey 사용.
  - 기대: tenpou 데미지 100000 고정, 빨강 큐브 인카운터 시작 시 cubekey 미소모.
- [ ] **A-39 forceThirdPersonViewWhenRidingMech (기본 true)** 🟡
  - 절차: 1인칭에서 Pmvc01 탑승 → 하차.
  - 기대: 탑승 순간 3인칭 후방으로 전환, 하차 시 이전 시점 복원. false면 변경 없음.
- [ ] **A-40 targetLock 3종 (기본 모두 true)** 🟡
  - 절차: 메크 탑승, 근처에 바닐라 몹·다른 플레이어·다른 Pomkots 차량 배치 → U(lock). 각 옵션 false 후 반복.
  - 기대: targetLockNonPomkotsMobs/Players/PomkotsVehicles가 false인 대상은 락온 후보에서 제외.
- [ ] **A-41 flightControlType (숨김, 기본 SUPER_BOOST_STYLE)** 🔴
  - 절차: JSON에서 `"flightControlType": "SIMPLE_FLIGHT_SIM"`으로 바꾸고 재시작 → flightunit 장착 Pmvc01 비행모드.
  - 기대: SUPER_BOOST_STYLE은 마우스 회전량 제한(아케이드), SIMPLE_FLIGHT_SIM은 기체 쿼터니언 기준 자유 카메라(3인칭 시 위 4·뒤 14블록).
- [ ] **A-42 missionMaxForcedChunks (숨김, 1024/2048)** 🟡
  - 절차: 값을 1로 낮춘 뒤 `/pomkots:mission start @s pomkotsmechs:samples/basic_sample`(loaded_areas 33×33).
  - 기대: 인스턴스당/전체 강제 로드 청크 한도 초과로 미션 시작 실패 메시지. 기본값에서는 정상 시작.

## A-5 데이터팩 · 외부 정의 로더 (config/datapack, config/definition)

- [ ] **A-43 커스텀 데이터 8종 로드** 🟡
  - 절차: 로그 확인 + `/pomkots:raidstart raid_survival_01 "" ""`(raid.json), 파츠 툴팁(parts.json), 트레이더(trader_pool.json, 현재 비어 있음), 아레나 상대(arena_fighter_pool.json: Yuta, Steve, Alex, John Do, Elder).
  - 기대: `data/pomkotsmechs/{parts,enemies,raid,chest,trader_pool,arena_fighter_pool,assets,circuit_skills}.json` 모두 반영. enemies 30종(full_template, pmss01~pmb99), parts 57키, circuit skill 47종, raid 10종.
- [ ] **A-44 외부 데이터팩 덮어쓰기/우선순위** 🟡
  - 준비: 월드 datapacks에 `data/pomkotsmechs/enemies.json`(pms01 health 1) 팩 추가.
  - 절차: `/reload` → `/summon pomkotsmechs:pms01` 후 체력 확인.
  - 기대: 모드 본체(packId=pomkotsmechs) → 이름에 pomkotsmechs 포함 애드온 → 기타 데이터팩 순으로 적용되어 데이터팩 값이 최종. JSON 오류 파일은 로그 `Failed to handle resource`만 남기고 나머지는 로드.
- [ ] **A-45 외부 정의 시드 복사(config/pomkotsmechs)** 🟢
  - 절차: 첫 기동 후 `config/pomkotsmechs/{missions,cutscenes,radio}` 확인 → `missions/samples/basic_sample.json` 삭제 → 재기동.
  - 기대: 최초에 samples/basic_sample.json, samples/basic_orbit.json, samples/basic.json 복사 + `.definitions_initialized` 마커 생성. 마커에 기록된 시드는 삭제해도 재복사되지 않음(사용자 삭제 존중).
- [ ] **A-46 외부 정의 핫 리로드** 🟢
  - 절차: `config/pomkotsmechs/radio/samples/basic.json` 문구 수정 → `/pomkots:mission reload` → `/pomkots:radio play @s pomkotsmechs:samples/basic_welcome`. 또 미션 실행 중 reload, 깨진 JSON으로 reload.
  - 기대: "Reloaded 1 missions, 1 cutscenes, and 1 radio messages from <경로>" 후 수정 문구 표시. 미션 활성 중엔 "Definitions cannot be reloaded while N mission instance(s) are active". 파싱 실패 시 "Definition reload failed; previous definitions remain active" 및 기존 정의 유지(원자적 교체).

## A-6 명령어 (command/PomkotsCommands.java)

- [ ] **A-47 권한 요구 수준** 🟡
  - 절차: OP 권한 없는 플레이어로 각 명령 자동완성 확인.
  - 기대: `pomkots:radio`, `pomkots:cutscene`, `pomkots:mission`은 권한 2 필요(비OP에게 숨김). `pomkots:raidstart`, `pomkots:register_radartarget`, `pomkots:reset_boss_pos`는 권한 제한 없음(누구나 실행 가능, 현재 동작).
- [ ] **A-48 /pomkots:raidstart — defense** 🟡
  - 준비: `/setblock ~ ~ ~3 pomkotsmechs:corestone`.
  - 절차: 100블록 이내에서 `/pomkots:raidstart raid_01 "say ok" "say ng"` → 같은 명령 재실행 → 코어스톤 없는 곳에서 실행.
  - 기대: 반경 100(정육면체 탐색) 내 최근접 코어스톤에서 레이드 시작 "Raid Started". 진행 중 재실행 시 "Another raid is active now.". 코어스톤 없으면 "No nearby block of type ... found.". 종료 시 성공/실패 명령 실행.
- [ ] **A-49 /pomkots:raidstart — survive/sweep/activate** 🟡
  - 절차: `/pomkots:raidstart raid_survival_01 "" ""`, `yellow_cube_default`(sweep), `yellow_cube_boss_activate`(activate).
  - 기대: 실행 위치에 raid_controller 엔티티 생성 + "Raid Started". 웨이브 타이틀/몹 스폰은 레이드 담당 섹션.
- [ ] **A-50 /pomkots:raidstart — 오류 분기** 🟢
  - 절차: `/pomkots:raidstart nope "" ""`, `/pomkots:raidstart yellow_cube_boss "" ""`(type=sweep_boss_box).
  - 기대: "Undefined raid: nope", "Undefined raid type: sweep_boss_box". 반환값은 항상 1.
- [ ] **A-51 /pomkots:register_radartarget** 🔴
  - 준비: `/give @s pomkotsmechs:pomkots_datapad`(메인 인벤토리).
  - 절차: `/pomkots:register_radartarget @s Base coord 100 64 100` → 데이터패드 열어 확인. 데이터패드 없이 실행.
  - 기대: "Registered radar target: Base at ..." + 데이터패드 NBT에 CoordTarget(현재 차원) 추가. 없으면 "<이름> does not have a Pomkots Data Pad". (pomkots_radar 아이템은 대상 아님)
- [ ] **A-52 /pomkots:reset_boss_pos** 🟡
  - 절차: 보스 소환 → `/data get entity @e[type=pomkotsmechs:pmb03,limit=1] UUID`로 UUID 확인 → `/pomkots:reset_boss_pos <uuid> ~10 ~ ~`.
  - 기대: 보스가 블록 중앙으로 텔레포트, 비활성(AI_MODE_INACTIVE)로 전환, "Boss moved!". 보스가 아닌 UUID면 "Entity not found". (성공해도 반환값 0)
- [ ] **A-53 /pomkots:radio play / stop** 🔴
  - 절차: `/pomkots:radio play @s pomkotsmechs:samples/basic_welcome` → 즉시 `... replace` / `... queue` → `/pomkots:radio stop @s`. 없는 ID도 실행.
  - 기대: 무전 HUD(화자·초상·텍스트 60틱) 표시, "Playing radio message ... for 1 player(s)". replace는 현재 메시지 대체, queue는 대기열. stop은 "Stopped radio for 1 player(s)". 미등록 ID는 "Unknown radio message: ...".
- [ ] **A-54 /pomkots:cutscene play_pos / play_entity** 🔴
  - 절차: `/pomkots:cutscene play_pos @s pomkotsmechs:samples/basic_orbit ~ ~ ~`, `/pomkots:cutscene play_entity @s pomkotsmechs:samples/basic_orbit @e[type=pomkotsmechs:pms01,limit=1]`.
  - 기대: 페이드 후 반경 6·높이 2.5·2°/틱 궤도 카메라(동→남→서→북 순서, 위에서 북쪽을 위로 보면 시계 방향, `clockwise:false`) 60틱, 종료 후 원래 시점 복원. 다른 차원 플레이어는 제외. 미등록 ID "Unknown cutscene".
- [ ] **A-55 /pomkots:mission start (+ 성공/실패 명령)** 🔴
  - 절차: `/pomkots:mission start @s pomkotsmechs:samples/basic_sample` → 동일 명령에 `"say success" "say fail"` 추가.
  - 기대: 플레이어 위치를 앵커로 시작. 5틱 무전, 50틱 컷신, 140틱 경과 시 성공 연출(200틱 제한). 오버라이드 시 성공 때 "say success" 실행. 미등록 ID "Unknown mission: ...".
- [ ] **A-56 /pomkots:mission start_near_corestone** 🟡
  - 절차: 코어스톤 근처(100블록, 로드된 청크)에서 실행 → 같은 코어스톤으로 재실행 → 코어스톤 없는 곳에서 실행.
  - 기대: 코어스톤 위치가 앵커. 사용 중이면 "The selected Core Stone is already in use.", 없으면 "No loaded Core Stone was found within 100 blocks." + 실패 명령 실행.
- [ ] **A-57 /pomkots:mission start_at / start_at_mission_anchor** 🟡
  - 준비: `/setblock ~ ~ ~2 pomkotsmechs:mission_anchor{pomkotsmechsMissionAnchorId:"a1"}`.
  - 절차: `/pomkots:mission start_at @s pomkotsmechs:samples/basic_sample 0 64 0`, `/pomkots:mission start_at_mission_anchor @s pomkotsmechs:samples/basic_sample a1`, 없는 ID `zz`.
  - 기대: 지정 좌표/512블록 이내 최근접 앵커(ID 일치) 기준 시작. 없으면 "No loaded Mission Anchor with id 'zz' was found within 512 blocks.".
- [ ] **A-58 /pomkots:mission list / debug / stop / stop_instance** 🟢
  - 절차: 미션 시작 → `list` → 출력된 UUID로 `debug <uuid>` → `stop @s` → 다시 시작 후 `stop_instance <uuid>`.
  - 기대: list "Active missions: N" + "uuid | mission | owner= | stage= | tick=". debug는 state/participants/fired/groups 등 출력. stop은 ABORTED 종료, 미보유 시 "The player does not own an active mission". 잘못된 UUID "Mission instance not found".

## A-7 Forge 전용 · 호환 (forge/, compat/)

- [ ] **A-59 월드 프리셋 pomkots_world 자동 선택 (Forge+LostCities)** 🔴
  - 준비: Forge + lostcities, `survivalModeEnabled: true`.
  - 절차: 싱글플레이 → 새 월드 만들기 → 월드 탭 확인.
  - 기대: 월드 유형 기본값이 pomkotsmechs:pomkots_world(오버월드 large_biomes 노이즈 + 바닐라 네더/엔드), 시드 `-7229487307260543510` 자동 입력, keepInventory ON, LostCities 프로필이 `00_pomkots_world`를 복사한 "customized"로 설정.
  - ➖ 범위 제외(Fabric 전용). 프리셋 JSON(large_biomes 오버월드)은 데이터라 이식할 수 있지만, 시드·keepInventory 자동 설정과 프로필 연동은 Forge mixin과 LostCities에 묶여 있다. 이식 여부는 README "결정 사항" 참고.
- [ ] **A-60 프리셋 전환 시 원복** 🔴
  - 절차: A-59 화면에서 월드 유형을 "기본"으로 변경 → 다시 pomkots_world로.
  - 기대: 다른 유형 선택 시 시드(해당 값일 때) 비움, keepInventory OFF, LostCities 프로필 해제. 되돌리면 다시 설정. `survivalModeEnabled:false`이거나 lostcities 미설치면 아무 변경 없음.
  - ➖ 범위 제외(Fabric 전용, A-59와 같은 이유).
- [ ] **A-61 LostCities 도시 BGM** 🔴
  - 준비: A-59 월드(survivalModeEnabled true).
  - 절차: 도시 청크로 이동 후 5초 대기 → 도시 밖으로 이동.
  - 기대: isCity 청크에서 RUIN_CITY BGM(바닐라 3곡+모드 곡 후보), 벗어나면 NONE으로 페이드아웃.
  - ➖ 범위 제외(Fabric 전용). LostCities 연동이 없으면 도시 BGM 상태는 발생하지 않는다.
- [ ] **A-62 Forge HUD 오버레이 숨김** 🔴
  - 절차: Forge에서 Pmvc01 탑승 → 체력/갑옷/탈것 체력/허기 표시 관찰.
  - 기대: `player_health`, `mount_health`, `armor_level` 오버레이 취소(ClientRenderEvents), "hide_mech_hud" 오버레이가 left/rightHeight 0으로 설정. 하차 시 원복. (Fabric은 GuiMixin이 담당 — A-70)
  - ➖ 범위 제외(Fabric 전용). 같은 기능은 Fabric에서 GuiMixin이 맡으므로 A-70으로 확인한다.
- [ ] **A-63 Forge 전용 아이템 렌더 확장** 🔴
  - 절차: Forge에서 파츠(altairbody), carton을 손에 들기 / pomkotsarmor·wandererarmor 착용.
  - 기대: IClientItemExtensions로 GeckoLib 커스텀 아이템 렌더러·GeoArmorRenderer 적용(바닐라 평면 아이콘 아님).
  - ➖ 범위 제외(Fabric 전용). 같은 기능은 Fabric 쪽 렌더러 등록으로 확인한다(I-06, I-100).
- [ ] **A-64 Third Person 호환** 🟡
  - 절차: leawind_third_person 설치 상태에서 메크 탑승/하차.
  - 기대: 크래시 없음. ThirdPersonCompat.enable/disable은 빈 구현(no-op)이라 연동 동작 없음 — 시점은 A-39 로직만 적용.
  - ⚠️ 26.3: 의존성 제거 결정(2026-12-16). leawind 없이 기동하고 탑승/하차 시점이 A-39대로 동작하면 통과. leawind를 함께 설치해도 크래시가 없어야 한다(설치 가능한 26.3 버전이 있을 때만).

## A-8 tags / save / util

- [ ] **A-65 엔티티 태그 그룹** 🔴
  - 절차: pms01, pmss01, pmt01, pmb03 소환 후 `/execute if entity @e[type=#pomkotsmechs:pms_series]` 등 pmb_series/pmss_series/pmt_series/scan_targets 확인.
  - 기대: 각 태그 매치. scan_targets = pmvc01 + pmt/pms/pmss/pmb 시리즈 태그(pmb_series는 pmb01·pmb01mk2·pmb02~08; pmb99·pmc01/02·pmv0x는 미포함).
- [ ] **A-66 스캔 하이라이트(엔티티 태그 + 블록)** 🔴
  - 절차: Pmvc01 탑승 후 개인 스캔(스캔 기능, 메크 담당) 실행, 주변에 pms01·상자·배럴 배치.
  - 기대: scan_targets 엔티티가 녹색(#40FF80) 발광 윤곽(EntityScanHighlight/ColorMixin), 자신이 탄 기체는 제외. 상자/배럴 하이라이트는 LevelRendererMixin 경유 렌더. (블록 태그 `pomkotsmechs:scan_targets`[chest, trapped_chest, barrel]는 Java에서 참조하지 않음)
- [ ] **A-67 메크 위치 SavedData** 🔴
  - 절차: Pmvc01 소환 후 1000블록 이상 이동해 청크 언로드 → Mech Salvager 열기 → 서버 재시작 후 다시 열기.
  - 기대: 언로드 시 UUID·차원·청크가 overworld `pomkotsmechsSaveData`에 기록되어 Salvager가 원격 메크를 인식/소환. 재시작 후 유지.
- [ ] **A-68 전기 스파크 이펙트(Server→Client)** 🔴
  - 절차: 보스 스턴 게이지를 채우거나 소형몹 전기 스턴 유발(무기 담당), 150블록 밖 플레이어와 비교.
  - 기대: 반경=높이/2(소형) 구면에서 2초간 40개(소형) / 보스는 높이×0.65 반경·100개 electric_spark 파티클. 150블록 밖 플레이어에게는 미전송.
- [ ] **A-69 Utils 공통 로직 스모크** 🟢
  - 절차: Mech Workbench 수리/자동보급 버튼(메시지 `{text.pomkotsmechs.messages.pmvc01.repair}` 형식), 인벤토리 가득 찬 상태로 키카드 발급(sgc).
  - 기대: `{key}` 형식 문자열이 번역문으로 표시(string2Component). 가득 차면 "Inventory is full!" 후 키카드 미지급.

## A-9 Mixin (pomkotsmechs.mixins.json: 공통 6 + 클라 18, Forge 1, 미등록 7)

- [ ] **A-70 GuiMixin — 탑승 중 바닐라 HUD 숨김** 🔴
  - 절차: Pmvc01 탑승 → 핫바/조준점/체력·허기/탈것 체력/점프바/경험치바/선택 아이템 이름 관찰 → 인벤토리 표시 모드·빌드 모드 전환.
  - 기대: 모두 숨김. Pmvc01은 인벤토리 표시/빌드 모드일 때만 핫바 표시. 하차 시 원복.
- [ ] **A-71 CameraMixin(+CameraAccessor) — 1인칭 콕핏 카메라/흔들림** 🔴
  - 절차: Pmvc01·Pmv03 탑승 후 F5로 1인칭 전환, 피격/폭발 근처.
  - 기대: 1인칭 카메라가 기체 메인 카메라 본 위치로 이동. 1인칭에서 ClientScreenShake(위치·회전 흔들림) 적용, 3인칭은 미적용.
- [ ] **A-72 CameraMixin — 컷신/아레나 카메라** 🔴
  - 절차: A-54 컷신 실행, 아레나 오프닝.
  - 기대: cutscene_camera/arena_camera 시점에서 대상 바라보기(lookAt), fixed/direct-approach 모드 보간 회전.
- [ ] **A-73 FlightFovMixin + EntityFlightTurnMixin** 🔴
  - 절차: flightunit 장착 Pmvc01 비행모드에서 부스트, 마우스 급회전.
  - 기대: 부스트 블렌드에 비례해 FOV 최대 +11. SUPER_BOOST_STYLE에서 LocalPlayer.turn 입력이 제한되어 재생(회전 속도 상한), SIMPLE_FLIGHT_SIM에선 무제한.
- [ ] **A-74 TurnToLockonTarget** 🔴
  - 절차: 탑승 중 적 하드 락온(U) 후 마우스 이동.
  - 기대: 락온 중 MouseHandler.turnPlayer의 회전이 취소되고 TargetLocker가 시점을 타깃으로 고정.
- [ ] **A-75 BotDriverRenderer — 탑승자 위치 보정** 🔴
  - 절차: 3인칭에서 Pmvc01/Pmv0x/Pmb01 탑승 모습 관찰, 풀커버 헤드 장착 Pmvc01, Pmb99 위 Pmvc01.
  - 기대: 플레이어 모델이 좌석 위치로 평행이동(풀커버 헤드면 1블록 낮춤, pmb99 탑승 시 추가 오프셋).
- [ ] **A-76 ItemRendererMixin + PlayerRendererMixin — 콕핏 렌더** 🔴
  - 절차: Pmv03 또는 풀커버 헤드 Pmvc01 탑승, 1인칭에서 손/아이템 표시.
  - 기대: 1인칭 손·아이템 렌더 시 콕핏 HUD 모델이 고정 위치(0.5,-1.8,0.1, Y180°, 피치/2)로 추가 렌더.
- [ ] **A-77 LevelRendererMixin — 레이더 화살표/스캔 블록 하이라이트** 🔴
  - 절차: 데이터패드에 좌표 등록(A-51) 후 레이더 표시, 스캔 실행.
  - 기대: 월드 렌더 마지막에 레이더 화살표(와이어프레임+삼각형)와 스캔 블록엔티티 하이라이트 표시.
- [ ] **A-78 EntityRenderDispatcherMixin — 수중 투사체 숨김** 🔴
  - 절차: 물 위(카메라가 물 밖)에서 수중으로 미사일/탄 발사, 이후 잠수해서 관찰.
  - 기대: 카메라가 물 밖이면 수면 0.02 아래 Pomkots 투사체 미표시, 카메라가 물속이면 표시.
- [ ] **A-79 LivingEntityMixin — 탑승자 무적/미션 몹 드롭 억제** 🔴
  - 절차: Pomkots 차량 탑승 중 `/damage @s 10`, `/kill @s`, 용암·낙하 피해. `/summon minecraft:zombie ~ ~ ~ {Tags:["pomkots_mission:test"]}` 처치.
  - 기대: 탑승 중 플레이어 hurt가 항상 false(모든 피해 무효, /kill도 무효). 태그 `pomkots_mission:` 접두 적대몹은 드롭·경험치 없음(보스 제외, suppressDeathDrops 보스는 드롭 취소).
- [ ] **A-80 AttributesMixin — 최대 체력 상한 100000** 🔴
  - 절차: `/attribute @s minecraft:generic.max_health base set 50000` → `... get`.
  - 기대: 50000 반환(바닐라 상한 1024 대신 100000). 보스 체력(1024 이상) 정상 적용.
- [ ] **A-81 ElevatorCollisionMixin — 대형 엘리베이터 충돌** 🔴
  - 절차: `/summon pomkotsmechs:elevator_large`(32×1) 위 가장자리(중심에서 15블록)에 올라서기.
  - 기대: 엔티티 충돌 질의를 수평 18블록 확장해 넓은 플랫폼 가장자리에서도 떨어지지 않음. 클라 탑승자 충돌 처리 중복 없음.
- [ ] **A-82 MultiPlayerGameModeMixin + LocalPlayerMixin — 탑승 중 상호작용 차단** 🔴
  - 절차: 탑승 중 좌클릭(블록 파괴/엔티티 공격), 우클릭(블록·아이템·엔티티).
  - 기대: startDestroyBlock false, useItemOn/useItem/interact FAIL, attack 취소, 팔 휘두르기(swing) 애니메이션 없음. 좌·우클릭은 무기 입력으로만 사용(A-21).
- [ ] **A-83 MusicManagerMixin — 바닐라 BGM 억제** 🔴
  - 절차: A-27처럼 모드 BGM 재생 상태 유도.
  - 기대: 억제 중 매 틱 nextSongDelay=72000·바닐라 곡 정지. 억제 해제 후 바로 바닐라 곡이 나오지 않음(지연 유지).
- [ ] **A-84 SoundBufferLibraryMixin — 암호화 BGM 복호** 🔴
  - 준비: 배포 jar(bgm/*.dat 포함).
  - 절차: `/playsound pomkotsmechs:battle_boss music @s`.
  - 기대: `bgm/*.ogg` 요청을 `.dat`(AES/CBC, 앞 16바이트 IV)로 대체해 복호 스트리밍 재생. .dat가 없으면 로그에 IO 오류, 무음.
- [ ] **A-85 PlayerMixin/PlayerEntityMixin/LocalPlayerAccessor/GuiGraphicsAccessor 등 비기능 확인** 🟡
  - 절차: 코드/로그 확인 + A-26 결과 재확인.
  - 기대: PlayerMixin.dropEquipment만 기능(A-26). PlayerEntityMixin·LocalPlayerAccessor는 본문 주석(빈 mixin), LivingEntityRendererMixin은 체력바 호출 주석(무동작). 미등록(비활성) 7개: FallbackResourceManagerMixin, MultiPackResourceManagerMixin, PathPackResourcesMixin, PackRepositoryMixin, ReloadableResourceManagerMixin, GuiGraphicsAccessor, ProjectileMixin(@Mixin 주석) — 적용되지 않음이 정상.

## A-10 리소스 데이터 (data/pomkotsmechs, lang)

- [ ] **A-86 레시피 11종** 🔴
  - 절차: 제작대에서 각 패턴 제작 — cubekey(cubekeyfragment 2×2), pellet×8(석탄 6 + 철 3), repairkit(너겟 5 + 철 4), magazinerifle/machinegun/shotgun/gatling/grenade/missile/missilelarge(철·화약·너겟 조합), p_titanium_ingot(너겟 9).
  - 기대: 각 결과물 생성(category misc). 레시피북: cubekey 외 10종은 ride_the_mech 발전과제 보상으로 해금.
- [ ] **A-87 발전과제 10종** 🔴
  - 절차: 진입 직후 발전과제 탭 확인 → 메크 첫 탑승 → pmb03 처치 → 아레나 등록/랭크 → raid yellow_cube_mini 클리어(`/pomkots:raidstart yellow_cube_mini "" ""` 실행 후 20틱에 나오는 소형 몹 5마리를 2400틱 안에 처치하거나 MS-47 절차를 따른다). arena_rank_c/b/a/s는 레이팅 300/600/900/1200 이상이 필요하므로(ArenaRank.java) `/advancement grant @s only pomkotsmechs:pomkots_mechs/arena_rank_c` 등으로 표시만 확인하고, 코드 부여 경로는 arena_rank_d로 대표 확인한다.
  - 기대: root(tick 트리거, 돌 배경)가 즉시 달성. ride_the_mech(탑승 시 코드로 부여, 레시피 10종 해금), defeat_pmb03(player_killed_entity), arena_register, arena_rank_d/c/b/a/s(E는 D로 부여), raid_01(일본어 하드코딩 제목). 나머지는 hidden=true라 달성 전 비표시.
- [ ] **A-88 루트 테이블** 🔴
  - 절차: `/loot give @s loot pomkotsmechs:pomkotscube/base/loot_yellow` 등 29개 경로 실행, pmb03 처치.
  - 기대: 각 테이블 아이템 지급(예: base/loot_yellow 3 pools: 철·pellet·탄창·티타늄/cubekeyfragment/설계도). entities/pmb03은 pomkotscube/factory/red_boss_box를 참조해 재료·설계도 드롭.
- [ ] **A-89 구조물 NBT 2종** 🟡
  - 절차: `/place template pomkotsmechs:quarry_bulldozer_e ~ ~ ~`, `/place template pomkotsmechs:quarry_cargo_a ~10 ~ ~`.
  - 기대: 구조물 배치 성공(DataFixer 경고 없이).
- [ ] **A-90 언어 파일 en_us/ja_jp** 🟢
  - 절차: 언어를 English(US) / 日本語 / 한국어로 바꿔 아이템·설정·발전과제·미션 텍스트 확인.
  - 기대: 크리에이티브 탭 이름 6종, 설정 항목명(`text.autoconfig.pomkotsmechs.*`) 번역 표시. en_us 618키 / ja_jp 865키 / ko_kr 867키(2026-12-26 추가, en과 ja의 합집합) — 영어에서는 미션 관련 249키가 원문 키로 표시됨(현재 동작). en 전용 2키(pomkots_spanner 등).
- [ ] **A-91 샘플 정의(pomkots_missions/cutscenes/radio)** 🟡
  - 절차: A-55 미션 1회 완주.
  - 기대: radio(speaker 번역키, player_model 초상 efe 스킨, 60틱) → cutscene orbit → 140틱 성공 연출이 순서대로 동작. 서버 리소스로 시드가 제공되지 않으면 initialize 실패 로그 `Bundled definition seeds were not available`.

## 기준선 메모 (A)
- 기본 설정에서 파츠 레벨이 항상 최대: `enablePartsLevelCompatibility`(기본 true)일 때 `getLevel`은 레거시 키 `Level`만 읽고, `setLevel`은 `pomkotsmechsLevel`에 쓰므로 매번 최대 레벨로 덮어씀. (items/parts/BasePartsItem.java:169-195)
- `nonDestructiveBlocks`/`nonDropBlocks` 집합은 설정 저장 리스너에서만 채워짐 → 기동 직후 설정을 한 번 저장하기 전까지 bedrock 등이 보호되지 않을 수 있음. (PomkotsMechs.java:1407-1418, util/Utils.java:214-283)
- 탑승 중 플레이어는 모든 피해 무효(/kill 포함, 공허 낙하 포함). (mixin/LivingEntityMixin.java:19-27)
- 명령어 `pomkots:raidstart`, `register_radartarget`, `reset_boss_pos`에 권한 검사 없음. (command/PomkotsCommands.java:57-83)
- raidstart survive/sweep/activate는 `source.getPlayer().getUUID()` 사용 → 커맨드블록/콘솔 실행 시 NPE(예외 전파). defense는 플레이어 없으면 "Another raid is active now." 오표시. raid.json의 `sweep_boss_box` 타입은 명령에서 미지원. 반환값 항상 1. (command/PomkotsCommands.java:641-743)
- raidstart defense는 201³ 블록을 동기 스캔 → 실행 시 순간 렉. (command/PomkotsCommands.java:662)
- register_radartarget는 레이더가 아니라 데이터패드를 찾음(메인 인벤 `items`만, 오프핸드 제외). (command/PomkotsCommands.java:615, 634-639)
- reset_boss_pos 성공 시에도 반환 0. (command/PomkotsCommands.java:599)
- 오프닝 화면은 첫 접속이 아니라 "점수 0으로 초기화된 이후의 접속"부터 표시. (survival/SurvivalInitActions.java:44-50)
- Forge는 `onServerStarted`를 매 로그인마다 호출(멱등). (forge/ServerModEvents.java:19)
- ServerBGMTracker의 LAST/FORCE 맵이 로그아웃 시 정리되지 않음 → 재접속 후 서버가 상태 변화 없다고 판단해 BGM이 재전송되지 않을 수 있음. `isBossNearby` 미사용. (sounds/bgm/ServerBGMTracker.java:20-34, 75)
- 락온/파츠워크벤치/레이더 C2S 핸들러 일부가 `context.queue` 없이 네트워크 스레드에서 월드 접근. (PomkotsMechs.java:1682-1707, 1894-1965)
- ccn/ctx/sgc 패킷은 메뉴·소유권 확인 없이 UUID만으로 아무 Pmvc01 이름/색 변경·키카드 발급. (PomkotsMechs.java:1791-1833)
- 데이터팩 클라 동기화는 Java ObjectOutputStream 직렬화이며 접속 시에만 전송(/reload 후 미전송). 통합서버(Env.CLIENT)에선 서버 로직도 dataPackClient를 사용. (config/datapack/PomkotsDataPackManager.java:44, 65, 518-537; PomkotsMechs.java:1570-1585)
- circuit_skills.json은 리소스마다 레지스트리를 clear 후 등록 → 마지막 팩만 유효(병합 안 됨). trader/fighter/assets도 마지막 팩이 통째로 대체. (PomkotsDataPackManager.java:387, 483-491)
- PMB08은 Pmb07, PMS10은 Pms09, KARAN은 MechPilot 속성 팩토리를 사용. (PomkotsMechs.java:1440, 1457, 1469)
- PMS01~05에 SpawnPlacements만 있고 바이옴 스폰 등록이 없어 자연 스폰 없음. (PomkotsMechs.java:1505-1509)
- `mech_capsule_projectile` EntityType은 네임스페이스 없는 ID로 build. (PomkotsMechs.java:426)
- 키바인딩 이름("evasion" 등)과 카테고리("Pomkots-Bots")가 번역 키가 아님, 네임스페이스도 없음. (client/input/UserInteractionManager.java:95-99)
- `Utils.explode`는 ExplosionInteraction TNT/BLOW 등에서 아무것도 하지 않고 return. (util/Utils.java:823-828)
- ThirdPersonCompat는 빈 구현(no-op)인데 leawind_third_person은 필수 의존성. (compat/ThirdPersonCompat.java, fabric.mod.json, mods.toml)
- FireworkUtils, ModBlockTags.SCAN_TARGETS, PomkotsMechs.wrapModPack, EncryptedSoundPack, 리소스 복호 mixin 5종은 미사용/미등록(데드 코드). FallbackResourceManagerMixin 등은 `System.out.println` 디버그 출력 포함. (util/FireworkUtils.java:17, mixin/*ResourceManager*Mixin.java)
- en_us에 미션 관련 키 249개 누락(ja_jp 785 vs en_us 538). raid_01 발전과제 제목이 일본어 하드코딩. defeat_pmb03 description이 title 키 재사용. (assets/pomkotsmechs/lang, data/pomkotsmechs/advancements/pomkots_mechs/)
- chest.json의 mission 참조(pomkotsmechs:yellow_cube_normal 등)와 `base/red_boss_raid_2` 루트 테이블은 저장소에 정의/파일이 없음(외부 config 정의 필요). (data/pomkotsmechs/chest.json)
- 월드 프리셋 pomkots_world와 LostCities 연동은 Forge 전용(Fabric 리소스에 없음). LostCities 프로필 `00_pomkots_world`는 저장소에 없음(외부 제공 전제). (forge/src/main/resources/data/.../pomkots_world.json, CreateWorldScreenMixin.java:34, 101)
- Forge 빌드는 `forge/libs`의 geckolib-forge deobf jar·lostcities jar가 필요하나 저장소에 없음. mods.toml에 lostcities 의존성(옵션) 미기재. BGM `.dat/.ogg`는 .gitignore로 저장소에 없음.
- `data/pomkotsmechs/pack.mcmeta`(pack_format 48)가 네임스페이스 폴더 안에 있어 실제 팩 메타로 쓰이지 않음. `parts.bak.json`도 로드 대상 아님.
- Forge에서 탑승 시 허기 바는 ClientRenderEvents 취소 대상이 아님(Fabric은 GuiMixin이 renderPlayerHealth 전체 취소) → 로더별 HUD 차이 가능.

## 업그레이드 고위험 포인트 (A)
- PomkotsMechs.java — `new ResourceLocation(...)` 생성자 제거(1.21: fromNamespaceAndPath, 1.21.11+: Identifier로 개명). EntityType.Builder.build(String)→ResourceKey, Block/Item Properties에 setId 필수(1.21.2+).
- PomkotsMechs.java/PomkotsMechsClient.java — Architectury NetworkManager(FriendlyByteBuf, registerReceiver(ResourceLocation)) 40종 패킷을 CustomPacketPayload+StreamCodec으로 전면 재작성 필요. udp의 Java 직렬화도 재설계 대상.
- PomkotsMechs.java — `createMechTemplate`, ColorHandlerRegistry의 `getTag()/getOrCreateTag()` → 데이터 컴포넌트(CUSTOM_DATA/DYED_COLOR)·1.21.4 아이템 모델 tint 소스로 이전.
- PomkotsMechs.java — ArchitecturySpawnEggItem 색 인자(1.21.5에서 스폰알 색 제거, 텍스처 필요), CreativeModeTab 빌더, `ParticleType(..., DESERIALIZER)`+`codec()` → MapCodec/StreamCodec.
- PomkotsMechs.java — `GameRules.register("pomkotsmechsMapEditMode", Category.MISC, BooleanValue.create)` (1.21.9+ 게임룰 레지스트리화·이름 규칙 변경).
- PomkotsMechs.java — `SpawnPlacements.Type` → SpawnPlacementTypes, `EntityAttributeRegistry`/속성 ID의 `generic.` 접두 제거(1.21.2).
- client/input/UserInteractionManager.java — `KeyMapping(String, Type, int, String category)` (1.21.9에서 Category 객체), `player.input.up/down/left/right` → ClientInput.keyPresses.
- config/PomkotsConfig.java + fabric PomkotsModMenu, forge ConfigScreenHandler — Cloth Config/AutoConfig·ModMenu 26.x 대응판 존재 여부, Forge ConfigScreenHandler → NeoForge IConfigScreenFactory.
- config/datapack/PomkotsDataPackManager.java — `getResourceStack`, `Resource.source().packId()` 사용, Forge AddReloadListenerEvent(prepare 스레드에서 레지스트리 변경) → NeoForge AddServerReloadListenersEvent.
- save/PomkotsMechsSaveData.java — `computeIfAbsent(load, new, name)` → SavedDataType+Codec(1.21.5), CompoundTag getter Optional화(1.21.5).
- command/PomkotsCommands.java — `source.hasPermission(2)`(1.21.11 권한 체계 변경), `BlockPosArgument.getLoadedBlockPos`, `level.getChunk().getBlockEntities()`.
- mixin/LivingEntityMixin.java — `hurt(DamageSource,float)` → hurtServer(ServerLevel,...) / dropAllDeathLoot(ServerLevel,...) 시그니처 변경.
- mixin/PlayerMixin.java — `dropEquipment()`/Inventory.items·armor·offhand 필드 구조 변경(1.21.5 EntityEquipment), `EnchantmentHelper.hasVanishingCurse` 제거.
- mixin/AttributesMixin.java — Attributes가 Holder<Attribute> 레지스트리 방식으로 바뀌어 `<clinit>` ModifyArg 타깃 시그니처 불일치.
- mixin/ElevatorCollisionMixin.java — Level에 `getEntityCollisions` 오버라이드(인터페이스 default 메서드 의존), 1.21에서 충돌 API 변경 시 무력화.
- mixin/CameraMixin.java, CameraAccessor.java — Camera.setup 파라미터(Level/Entity/…)와 필드명 변경(1.21.x에서 setup 시그니처·rotation 필드 변화).
- mixin/GuiMixin.java — Gui 렌더 메서드가 Layer/HUD 요소 시스템으로 재편(1.21.x), Forge의 RenderGuiOverlayEvent·RegisterGuiOverlaysEvent(ClientRenderEvents/ClientModEvents)도 NeoForge RenderGuiLayerEvent로 교체.
- mixin/ItemRendererMixin.java, PlayerRendererMixin.java, BotDriverRenderer.java, LivingEntityRendererMixin.java, EntityRenderDispatcherMixin.java, LevelRendererMixin.java — RenderState 분리(1.21.2+), `render(T entity,...)` → `render(S state,...)`, LevelRenderer.renderLevel 파라미터·FrameGraph 변경, ItemRenderer.render 제거(1.21.4 ItemModel) → 대부분 재작성.
- mixin/TurnToLockonTarget.java — `LocalCapture.CAPTURE_FAILHARD`로 turnPlayer 지역변수 8개에 의존 → 1.21의 MouseHandler 변경 시 즉시 크래시.
- mixin/SoundBufferLibraryMixin.java, MusicManagerMixin.java — OggAudioStream/LoopingAudioStream 생성자·MusicManager 필드(nextSongDelay) 변경 가능.
- mixin/FlightFovMixin.java — GameRenderer.getFov 반환형(double→float, 1.21.2)·파라미터 변경.
- mixin/MultiPlayerGameModeMixin.java — useItemOn/useItem/interact 시그니처, InteractionResult 체계 변경(1.21.2 InteractionResult 재설계).
- forge/mixin/CreateWorldScreenMixin.java — `openFresh` 내부 생성자 시그니처를 하드코딩한 @ModifyArg, WorldCreationUiState API, LostCities 내부 클래스(ProfileSetup, GuiLCConfig) 직접 접근.
- forge/PomkotsMechsForge.java, ClientModEvents.java, DataPackLoader.java — Forge(FMLJavaModLoadingContext, DistExecutor, IClientItemExtensions.getCustomRenderer) API, 26.x에서 NeoForge 전환 시 전부 교체. EventBuses.registerModEventBus도 Architectury 신버전에서 제거.
- fabric/PomkotsMechsFabric.java — `ResourceManagerHelper.registerReloadListener`(Fabric API 신버전 ResourceLoader로 이동), fabric.mod.json의 `minecraft ~1.20.1`·java>=17(26.x는 Java 21+/25).
- data/pomkotsmechs/{recipes,advancements,loot_tables,tags/blocks,tags/entity_types} — 1.21 폴더 단수화(recipe/advancement/loot_table/tags/block/tags/entity_type), 레시피 ingredient `{"item":...}`→문자열, result `item`→`id`, 발전과제 icon `item`→`id`, `show_notification` 등 포맷 변경.
- forge/src/main/resources/data/pomkotsmechs/worldgen/world_preset/pomkots_world.json, pack.mcmeta(pack_format 15) — 팩 포맷/월드젠 스키마 갱신 필요.
- util/Utils.java — `Explosion`/`ExplosionNoDrop` 생성자·finalizeExplosion(1.21.2에서 ServerExplosion으로 분리), `getAdvancement`(AdvancementHolder), `Level.ExplosionInteraction`.
- util/CryptoUtil.java/BGM `.dat` — 사운드 로딩 경로 변경 시 복호 훅 위치 재확인 필요.
