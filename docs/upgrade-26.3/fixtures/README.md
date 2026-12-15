# MS-88~MS-131 픽스처 설치 안내

이 폴더의 파일은 [05-mission-arena.md](../05-mission-arena.md)의 MS-88~MS-131 테스트용 정의 파일이다. 모든 JSON은 문법 검사를 마쳤고, 미션·컷씬·라디오 파일은 1.20.1 파서 규칙(필수 키, id 중복, 수치 범위)에 맞춰 작성했으므로 한꺼번에 복사해도 reload가 실패하지 않는다. 일부 테스트는 일부러 오류를 내지만, 그 오류는 모두 이벤트 실행 시점에 나도록 만들었다. 로드 오류를 확인하는 단계(MS-88 ④)는 테스트 중에 사본을 직접 만들어 확인한다.

## 복사 위치

| 픽스처 폴더 | 복사할 위치 | 반영 방법 |
|---|---|---|
| `missions/test/` | `<게임폴더>/config/pomkotsmechs/missions/test/` | `/pomkots:mission reload` |
| `cutscenes/test/` | `<게임폴더>/config/pomkotsmechs/cutscenes/test/` | `/pomkots:mission reload` |
| `radio/test/` | `<게임폴더>/config/pomkotsmechs/radio/test/` | `/pomkots:mission reload` |
| `datapacks/<이름>/` | `<월드폴더>/datapacks/<이름>/` (전용 서버는 `world/datapacks/`) | MS-127·MS-128은 `/reload`, MS-129는 게임 완전 재시작 |

- `<게임폴더>`: 싱글이면 클라이언트 실행 폴더(`.minecraft` 또는 런처 인스턴스 폴더), 전용 서버면 서버 폴더. `config/pomkotsmechs/`는 첫 기동 때 만들어진다(MS-01).
- `/pomkots:mission reload`는 활성 미션이 하나라도 있으면 거부된다. 미션·컷씬·라디오 세 세트가 모두 파싱되어야 반영된다. 성공 메시지는 "Reloaded N missions, N cutscenes, and N radio messages from …".
- 데이터팩 `/reload`는 미션·컷씬·라디오 정의를 바꾸지 않는다(외부 정의는 위 명령으로만 반영).

## ID 규칙

- 미션·컷씬 ID: `pomkotsmechs:<복사 폴더 기준 상대 경로(.json 제외)>`. 예: `missions/test/ms088_conditions.json` → `pomkotsmechs:test/ms088_conditions`.
- 라디오 ID: 파일 경로와 상관없이 각 메시지의 `"id"` 값. `radio/test/ms126_portraits.json` 하나에 메시지 7개가 있다: `pomkotsmechs:test/ms126_slim`, `pomkotsmechs:test/ms126_wide`, `pomkotsmechs:test/ms126_entity_plain`, `pomkotsmechs:test/ms126_entity_offset`, `pomkotsmechs:test/ms126_entity_bust`, `pomkotsmechs:test/ms126_texture_offset`, `pomkotsmechs:test/ms126_entity_nonliving`.
- 따로 적지 않으면 미션은 명령을 실행한 플레이어(`@s`)가 소유자이고, 발이 있는 블록 위치가 앵커다. 모든 미션 픽스처의 콜백은 `say MS-xx result=${result}`다.

## 테스트별 파일과 시작 명령

| 테스트 | 파일(이 폴더 기준) | 준비·시작 명령 |
|---|---|---|
| MS-88 | `missions/test/ms088_conditions.json` | `/pomkots:mission start @s pomkotsmechs:test/ms088_conditions` |
| MS-89 | `missions/test/ms089_owner_dead.json` | `/pomkots:mission start @s pomkotsmechs:test/ms089_owner_dead` |
| MS-90 | `missions/test/ms090_owner_offline.json` | `/pomkots:mission start <A> pomkotsmechs:test/ms090_owner_offline` (전용 서버) |
| MS-90 | `missions/test/ms090b_suspend_timer.json` | `/pomkots:mission start <A> pomkotsmechs:test/ms090b_suspend_timer` (전용 서버) |
| MS-91 | `missions/test/ms091_entity_dead.json` | `/pomkots:mission start @s pomkotsmechs:test/ms091_entity_dead` |
| MS-92 | `missions/test/ms092_has_item.json` | `/pomkots:mission start <A> pomkotsmechs:test/ms092_has_item` (A·B 같은 팀) |
| MS-93 | `missions/test/ms093_allow_empty.json` | `/pomkots:mission start @s pomkotsmechs:test/ms093_allow_empty` |
| MS-94 | `missions/test/ms094_vehicle_health.json` | `/pomkots:mission start @s pomkotsmechs:test/ms094_vehicle_health` |
| MS-95 | `missions/test/ms095_reached_aabb.json` | `/pomkots:mission start @s pomkotsmechs:test/ms095_reached_aabb` |
| MS-96 | `missions/test/ms096_callbacks.json` | `/pomkots:mission start @s pomkotsmechs:test/ms096_callbacks`, 덮어쓰기: `… ms096_callbacks "say OVERRIDE ${result}" "say OVERRIDE-NG ${result}"` |
| MS-97 | `missions/test/ms097_participant_fail.json` | `/pomkots:mission start <A> pomkotsmechs:test/ms097_participant_fail` |
| MS-97 | `missions/test/ms097_participant_remove.json` | `/pomkots:mission start <A> pomkotsmechs:test/ms097_participant_remove` |
| MS-97 | `missions/test/ms097_participant_ignore.json` | `/pomkots:mission start <A> pomkotsmechs:test/ms097_participant_ignore` |
| MS-98 | `missions/test/ms098_anchor_facing.json` | `/setblock ~2 ~ ~ pomkotsmechs:mission_anchor[facing=east]` 후 `/pomkots:mission start_at @s pomkotsmechs:test/ms098_anchor_facing ~2 ~ ~` |
| MS-98 | `missions/test/ms098b_anchor_facing_spawn.json` | `/pomkots:mission start @s pomkotsmechs:test/ms098b_anchor_facing_spawn` |
| MS-99 | `missions/test/ms099_owner_facing.json` | `/pomkots:mission start @s pomkotsmechs:test/ms099_owner_facing` |
| MS-100 | `missions/test/ms100_tracked_entity.json` | `/pomkots:mission start @s pomkotsmechs:test/ms100_tracked_entity` |
| MS-101 | `missions/test/ms101_absolute_nether.json` | `/pomkots:mission start @s pomkotsmechs:test/ms101_absolute_nether` (오버월드에서) |
| MS-101 | `missions/test/ms101b_cross_dimension.json` | `/pomkots:mission start @s pomkotsmechs:test/ms101b_cross_dimension` |
| MS-102 | `missions/test/ms102_mission_anchor_multi.json` | 앵커 3개에 ID "spawnpt" 지정 후 `/pomkots:mission start @s pomkotsmechs:test/ms102_mission_anchor_multi` |
| MS-103 | `missions/test/ms103_dynamic_area.json` | `/pomkots:mission start @s pomkotsmechs:test/ms103_dynamic_area` |
| MS-103 | `missions/test/ms103b_dynamic_radius16.json` | `/pomkots:mission start @s pomkotsmechs:test/ms103b_dynamic_radius16` |
| MS-104 | `missions/test/ms104_cleanup_preserve.json` | `/pomkots:mission start @s pomkotsmechs:test/ms104_cleanup_preserve` |
| MS-105 | `missions/test/ms105_success_grace.json` | `/pomkots:mission start @s pomkotsmechs:test/ms105_success_grace` |
| MS-106 | `missions/test/ms106_spawn_spread.json` | `/pomkots:mission start @s pomkotsmechs:test/ms106_spawn_spread` |
| MS-107 | `missions/test/ms107_spawn_placement.json` | 유리 벽·돌 지붕을 만든 뒤 `/pomkots:mission start @s pomkotsmechs:test/ms107_spawn_placement` |
| MS-108 | `missions/test/ms108_modifiers_objective.json` | `/pomkots:mission start @s pomkotsmechs:test/ms108_modifiers_objective` |
| MS-109 | `missions/test/ms109_spawn_source_pmc02.json` | `/pomkots:mission start @s pomkotsmechs:test/ms109_spawn_source_pmc02` |
| MS-110 | `missions/test/ms110_carrier_pmc01.json` | `/pomkots:mission start @s pomkotsmechs:test/ms110_carrier_pmc01` |
| MS-111 | `missions/test/ms111_boss_state.json` | `/pomkots:mission start @s pomkotsmechs:test/ms111_boss_state` |
| MS-112 | `missions/test/ms112_activate_instant.json` | `/pomkots:mission start @s pomkotsmechs:test/ms112_activate_instant` |
| MS-112 | `missions/test/ms112b_activate_restore.json` | `/summon pomkotsmechs:pmb03 ~ ~ ~15 {pomkotsmechsBossActivated:0b,pomkotsmechsBossInactiveStanding:1b,Rotation:[180f,0f]}` 후 `/pomkots:mission start @s pomkotsmechs:test/ms112b_activate_restore` |
| MS-113 | `missions/test/ms113_piloted_mech_options.json` | `/pomkots:mission start @s pomkotsmechs:test/ms113_piloted_mech_options` |
| MS-114 | `missions/test/ms114_wingman_nearest.json` | `/pomkots:mission start <A> pomkotsmechs:test/ms114_wingman_nearest` (A·B 같은 팀) |
| MS-115 | `missions/test/ms115_transport_route.json` | 물길을 만든 뒤 `/pomkots:mission start @s pomkotsmechs:test/ms115_transport_route` |
| MS-116 | `missions/test/ms116_marker_tags.json` | `/pomkots:mission start @s pomkotsmechs:test/ms116_marker_tags` |
| MS-117 | `missions/test/ms117_drop_item_delay.json` | `/pomkots:mission start @s pomkotsmechs:test/ms117_drop_item_delay` |
| MS-118 | `missions/test/ms118_mission_effect.json` | `/pomkots:mission start @s pomkotsmechs:test/ms118_mission_effect` |
| MS-119 | `missions/test/ms119_command_options.json` | `/pomkots:mission start @s pomkotsmechs:test/ms119_command_options` |
| MS-120 | `missions/test/ms120_presentation_radio.json` | `/pomkots:mission start @s pomkotsmechs:test/ms120_presentation_radio` (MS-126 라디오 파일 필요) |
| MS-121 | `missions/test/ms121_cutscene_entity_group.json` | `/pomkots:mission start @s pomkotsmechs:test/ms121_cutscene_entity_group` (샘플 컷씬 사용) |
| MS-122 | `cutscenes/test/ms122_orbit_nofade_cw.json` | `/pomkots:cutscene play_pos @s pomkotsmechs:test/ms122_orbit_nofade_cw ~-10 ~1 ~` |
| MS-123 | `cutscenes/test/ms123_linear_relative.json` | `/pomkots:cutscene play_entity @s pomkotsmechs:test/ms123_linear_relative @e[tag=ms123,limit=1]`, `… play_pos … ~6 ~ ~` |
| MS-124 | `cutscenes/test/ms124_aerial.json` | `/pomkots:cutscene play_entity @s pomkotsmechs:test/ms124_aerial @e[tag=ms124,limit=1]` |
| MS-125 | `cutscenes/test/ms125_direct.json` | `/pomkots:cutscene play_entity @s pomkotsmechs:test/ms125_direct @e[tag=ms125,limit=1]` |
| MS-125 | `cutscenes/test/ms125_direct_orbit.json` | `/pomkots:cutscene play_entity @s pomkotsmechs:test/ms125_direct_orbit @e[tag=ms125,limit=1]` |
| MS-126 | `radio/test/ms126_portraits.json` | `/pomkots:radio play @s pomkotsmechs:test/ms126_slim` (그 밖의 ID는 아래 표) |
| MS-127 | `datapacks/pomkots_ms_watch/` | 월드 `datapacks/`에 복사 후 `/reload`. 미션 명령 없음(아레나 매치 진행) |
| MS-128 | `datapacks/pomkots_ms_raid/` | 월드 `datapacks/`에 복사 후 `/reload` → `/pomkots:raidstart ms128_spawn_random "say WIN" "say LOSE"` |
| MS-129 | `datapacks/pomkots_ms_trader/` | 월드 `datapacks/`에 복사 → 게임 완전 재시작 → `/summon pomkotsmechs:mech_trader ~3 ~ ~` |
| MS-130 | `missions/test/ms130_turret_hostile_mobs.json` | `/pomkots:mission start @s pomkotsmechs:test/ms130_turret_hostile_mobs` (서바이벌) |
| MS-131 | `missions/test/ms131_radar_register.json` | `/give @s pomkotsmechs:pomkots_datapad` 후 `/pomkots:mission start @s pomkotsmechs:test/ms131_radar_register` |

## 데이터팩 메모

- `pack.mcmeta`의 `pack_format`은 1.20.1 값 15다. 26.3에서는 형식 번호(또는 형식 범위 키)를 26.3 값으로 바꿔야 로드된다. `/datapack list`에서 경고를 확인한다.
- `pomkots_ms_watch`는 1.20.1 폴더명(`functions`, `tags/functions`)과 1.21 이후 폴더명(`function`, `tags/function`)을 모두 넣어 두었다. 버전에 맞는 쪽만 읽힌다. 로드되면 사이드바 "MS-127 watch"에 `arena_camera`·`cutscene_camera`·`mission_marker` 엔티티 수가 매 틱 표시된다. 시험이 끝나면 `/scoreboard objectives remove pms_watch` 후 데이터팩을 지운다.
- `pomkots_ms_raid/data/pomkotsmechs/raid.json`은 키 `ms128_spawn_random` 하나만 가진다. 모드의 raid.json과 키 단위로 병합된다.
- `pomkots_ms_trader/data/pomkotsmechs/trader_pool.json`은 `{"entries":[…]}` 형식으로 MATERIAL 10개, CONSUMABLE 10개, 일부러 소문자로 쓴 `"material"` 1개를 담았다. 상인 풀은 게임 실행당 한 번만 만들어지므로 복사 후 반드시 게임을 완전히 재시작한다.
- 세 데이터팩의 `raid.json`·`trader_pool.json` 경로는 이 모드가 직접 읽는 경로다. 26.3 이식 후 경로가 바뀌면 함께 옮긴다.

## 정리

- 시험이 끝나면 `config/pomkotsmechs/{missions,cutscenes,radio}/test/`를 지우고 `/pomkots:mission reload`. MS-102·MS-98에서 놓은 Mission Anchor 블록은 크리에이티브에서 `/setblock … air`로 지운다.
