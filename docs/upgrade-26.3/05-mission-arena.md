# 05. 미션·아레나·이벤트·월드 시스템 (MS-xx)

> 기준: 브랜치 `1.20.1` (커밋 `d3b3f76`, mod 0.0.1-alpha.8, MC 1.20.1). 범례와 결과 기록 방법은 [README](README.md) 참고.
> 기대 결과는 **코드 분석 기반**이며 1.20.1 실기 확인 전이다. 이 파일 끝의 "기준선 메모"는 현재 코드의 버그성 동작으로, 업그레이드 후 회귀로 오인하지 말 것.

> 1.20.1(Architectury Fabric/Forge) → 26.3 포팅 후 수동 회귀 테스트. 공통 준비: 크리에이티브 싱글월드(치트 ON, OP 4), 언어 English(번역키 표시 확인용). 블록/아이템은 실험 탭 "item_group_zzexperimental" 또는 `/give @s pomkotsmechs:<id>`.
> 외부 정의 파일 위치: `<게임폴더>/config/pomkotsmechs/{missions,cutscenes,radio}`. 미션·컷씬 정의 ID는 `pomkotsmechs:<상대경로>`(예: `pomkotsmechs:samples/basic_sample`). 라디오 메시지 ID는 파일 경로와 상관없이 각 메시지의 `"id"` 값이다(예: `pomkotsmechs:samples/basic_welcome`, RadioMessageRegistry.java:72). BE/엔티티 NBT 키 접두사는 `pomkotsmechs`(예: `pomkotsmechsCubeMode`).
> 26.x에서 `/setblock … {NBT}` 문법은 유지되지만 BE 저장 API가 바뀌므로, NBT로 설정하는 항목은 설정값이 실제로 읽히는지까지 확인한다.
> 주의: 1.20.1 `/setblock`은 명령에 적은 NBT만으로 블록엔티티 `load`를 부르므로 빠진 키는 0이 된다(큐브 모드 0=Blue, 스포너 LastSpawnDay 0 등, PomkotsCubeBlockEntity.java:89-92, EntitySpawnerBlockEntity.java:262). 그래서 큐브·스포너 준비 명령에는 `pomkotsmechsCubeMode`, `pomkotsmechsLastSpawnDay:-1L`을 함께 적었다. 26.3에서 빠진 키가 어떻게 처리되는지는 이식 후 따로 기록한다.

## 미션 시스템

### 정의 파일 로딩·관리 명령
- [ ] **MS-01 외부 정의 seed 복사** 🟡
  - 준비: 새 게임 폴더(또는 `config/pomkotsmechs/` 삭제) 상태로 기동.
  - 절차: 월드 진입 후 `config/pomkotsmechs/` 확인 → 게임 재기동 후 다시 확인.
  - 기대: `missions/samples/basic_sample.json`, `cutscenes/samples/basic_orbit.json`, `radio/samples/basic.json`, `.definitions_initialized` 마커 생성(데이터팩 `pomkots_missions|pomkots_cutscenes|pomkots_radio` 리소스에서 복사). 두 번째 기동에서는 편집한 파일을 덮어쓰지 않음.
- [ ] **MS-02 /pomkots:mission reload 정상 재로드** 🟡
  - 준비: MS-01 완료, 활성 미션 없음.
  - 절차: `/pomkots:mission reload` 실행 → 데이터팩 `/reload`도 실행.
  - 기대: "Reloaded 1 missions, 1 cutscenes, and 1 radio messages from <config 경로>". 데이터팩 `/reload`로는 정의가 바뀌지 않음(이 명령으로만 반영).
- [ ] **MS-03 reload 거부(활성 미션)·파싱 실패 시 이전 정의 유지** 🟢
  - 준비: MS-05 미션 진행 중 / 별도로 `radio/samples/basic.json`을 깨진 JSON으로 편집.
  - 절차: ① 미션 진행 중 reload ② 미션 종료 후 깨진 JSON 상태로 reload ③ 복구 후 reload.
  - 기대: ① 실패 메시지, 거부. ② 실패 메시지, 미션·컷씬 정의도 이전 그대로(세 세트 모두 파싱 성공해야 반영). ③ 성공.
- [ ] **MS-04 /pomkots:mission list · debug** 🟢
  - 준비: MS-05 미션 실행 중.
  - 절차: `/pomkots:mission list` → 출력 uuid로 `/pomkots:mission debug <uuid>`. 권한 0 플레이어로도 시도.
  - 기대: list: `<uuid> | pomkotsmechs:samples/basic_sample | owner=<이름> | stage=introduction | tick=<n>`. debug: state/participants/stage/tick/fired/groups/dead/acquired 출력. 권한 2 미만은 명령 불가.

### 미션 엔드투엔드
- [ ] **MS-05 [E2E] 샘플 미션 1회 처음부터 끝까지** 🔴
  - 준비: MS-01 완료. 평지에서 서 있는 위치가 앵커가 됨.
  - 절차: `/pomkots:mission start @s pomkotsmechs:samples/basic_sample "say OK ${owner_name} ${result}" "say NG ${result}"` 실행 후 10초간 관찰.
  - 기대: 0틱: 우상단 HUD(0.8배, 폭 190) "MISSION  Basic External Definition Sample" / "Wait for the sample sequence to complete" / "10s"부터 감소. 5틱: 하단 중앙 420x84 라디오 패널(화자 "Sample Operator", 64px 플레이어 모델 초상 efe.png, "External radio definitions are working correctly.") + 열림/닫힘 SE. 50틱: 페이드 후 앵커+2 중심 반경 6·높이 2.5, 2°/틱으로 동→남→서→북 순서로 도는 궤도 컷씬(위에서 북쪽을 위로 보면 시계 방향, `clockwise:false`) 60틱 → 원 시점·회전 복귀. 140틱: 중앙 430x64 "MISSION COMPLETE"/"The external definition sample completed successfully" 60틱. 채팅 "[<이름>] OK <이름> success"(콜백이 소유자 명령 소스로 `/say`를 실행해 화자 접두어가 붙는다, MissionManager.java:660-680). HUD 소멸, list 비어 있음.
- [ ] **MS-06 [E2E] 전투형 커스텀 미션(스폰→섬멸→아이템 회수→목적지)** 🔴
  - 준비: `config/pomkotsmechs/missions/test/e2e.json` 작성: version 1, loaded_areas 앵커 ±48, stages ①"combat"(time_limit_ticks 2400, events at_tick 1 `pomkotsmechs:spawn_entities` group "g1" entries[{entity:"minecraft:zombie",count:3,position:{type:"anchor",x:5,y:0,z:0}}], success `pomkotsmechs:all_tracked_entities_dead` group "g1") ②"recover"(at_tick 1 `pomkotsmechs:drop_item` group "key", item{id:"minecraft:diamond"}, position 앵커+(0,1,8); success `pomkotsmechs:tracked_item_acquired` group "key") ③"return"(success `pomkotsmechs:player_reached` position 앵커+(0,0,-10) radius 3). `/pomkots:mission reload`. (주의: 단계 이벤트마다 `"id"`와 `"at_tick"`, 단계마다 `"time_limit_ticks"`(>0)가 필수다. ①의 이벤트에 `"id":"spawn_g1"`, ②의 이벤트에 `"id":"drop_key"`와 단계 `"time_limit_ticks":2400`, ③ 단계에 `"time_limit_ticks":2400`을 넣는다. 빠지면 reload가 "Definition reload failed; previous definitions remain active"로 실패한다, MissionDefinitionRegistry.java:167-199)
  - 절차: `/pomkots:mission start @s pomkotsmechs:test/e2e "say OK" "say NG"` → 좀비 3마리 처치 → 다이아 줍기 → 지점 이동.
  - 기대: ① HUD "TARGETS 3"→0, 좀비 위 빨강(210,4,2) 삼각 마커(화면 밖이면 가장자리 화살표), 좀비 드롭/XP 없음, 전멸 후 약 20틱 유예 뒤 다음 스테이지. ② 다이아 위 0.7x2.5 화살표 패널, "ITEM PENDING"→"ITEM ACQUIRED". ③ 청록(26,255,230) 영역 마커와 "DESTINATION", 도달 시 마커 12틱 닫힘 + 패널 닫힘 SE. 완료 후 "OK".

### 시작·종료 규칙
- [ ] **MS-07 중복 시작/참가 거부** 🟢
  - 준비: MS-05 미션 실행 중.
  - 절차: 같은 명령으로 다시 start. 1회차 확인 후 미션이 끝나면 `allow_concurrent_instances:false`로 바꿔 reload(활성 미션이 있으면 "Definitions cannot be reloaded while N mission instance(s) are active"로 거부된다) → A가 start → 진행 중 B가 같은 미션 start.
  - 기대: 1회차: 이미 참가 중이라 거부. 2회차: "The same mission is already running". 시작이 거부될 때마다 실패 콜백(MS-05 명령이면 "NG failure")이 실행된다(MissionManager.java:74-80).
- [ ] **MS-08 stop / stop_instance 중단** 🟢
  - 준비: MS-06 미션 combat 단계.
  - 절차: `/pomkots:mission stop @s`(다음 회차는 `/pomkots:mission stop_instance <uuid>`).
  - 기대: ABORTED: 목표 HUD·마커 소멸, 미션 BGM 해제, 스폰 엔티티 제거(cleanup_policy 기본 discard), list에서 제거.
- [ ] **MS-09 start_at / start_near_corestone** 🟡
  - 준비: 반경 100 안에 `/setblock ~3 ~ ~ pomkotsmechs:corestone`.
  - 절차: ① `/pomkots:mission start_at @s pomkotsmechs:samples/basic_sample 100 70 100` ② `/pomkots:mission start_near_corestone @s pomkotsmechs:samples/basic_sample` ③ ② 진행 중 다시 ②.
  - 기대: ① 컷씬 중심 (100,72,100). ② 코어스톤 위치가 앵커. ③ 이미 사용 중인 코어스톤이라 실패. 코어스톤이 없거나 미로드면 실패 메시지.
- [ ] **MS-10 start_at_mission_anchor (Mission Anchor 블록)** 🔴
  - 준비: `/setblock ~5 ~ ~ pomkotsmechs:mission_anchor` → `/data merge block ~5 ~ ~ {pomkotsmechsMissionAnchorId:"a1"}`.
  - 절차: `/pomkots:mission start_at_mission_anchor @s pomkotsmechs:samples/basic_sample a1`, 없는 id "zz"로도 실행. 서바이벌에서 블록 파괴 시도.
  - 기대: a1: 앵커 블록 기준으로 시작(반경 512 검색). zz: 실패 메시지. 블록 파괴 불가. ID는 BE NBT로만 설정 가능(UI 없음).
- [ ] **MS-11 owner 사망 → 실패 콜백** 🟢
  - 준비: 서바이벌 모드, MS-05 명령으로 시작.
  - 절차: 라디오가 뜬 직후 `/kill @s`.
  - 기대: owner_death=fail → 실패, 채팅 "NG failure". on_failure 프레젠테이션 미정의라 중앙 패널 없음. HUD 정리.
- [ ] **MS-12 owner 접속 종료 → 실패, 재접속 시 보류 콜백** 🟡
  - 준비: 전용 서버 + 클라이언트. MS-05 명령으로 시작.
  - 절차: 3초 후 접속 종료 → 10초 후 재접속.
  - 기대: 접속 종료 시 실패(owner_disconnect=fail). 콜백은 보류되었다가 재접속 직후 "NG failure" 출력.
- [ ] **MS-13 서버 재시작 시 고아 미션 정리** 🔴
  - 준비: 전용 서버, time_limit_ticks/success를 6000으로 늘린 샘플 reload 후 시작.
  - 절차: 진행 중 `/stop` → 재기동 → `/pomkots:mission list`.
  - 기대: 정지 시 전 인스턴스 ABORTED, 재기동 시 저장 데이터(`pomkotsmechs_missions`)의 잔여분도 "Recovered orphaned mission after server restart"로 ABORTED. list 비어 있음. 미션 태그 파일럿/기체 잔존물은 로드 시 제거.
- [ ] **MS-14 시간 제한 실패** 🟢
  - 준비: 샘플의 success ticks를 400으로 바꾸고 failure 조건(elapsed_time 200)을 지운 뒤 reload. (failure 조건이 남아 있으면 시간 제한보다 먼저 판정되어 시간 제한 경로가 확인되지 않는다, MissionManager.java:417-428. 이때 로그 사유는 "Stage time limit exceeded".)
  - 절차: start 후 10초 대기.
  - 기대: `time_limit_result: failure` → 200틱에 실패, 실패 콜백 실행.
- [ ] **MS-15 loaded_areas 바깥 위치 → 실패** 🟢
  - 준비: MS-06 정의의 spawn position x를 100(±48 밖)으로 변경 후 reload.
  - 절차: 미션 시작.
  - 기대: 채팅 "A mission entity spawn position (…) is outside loaded_areas. The mission will end." 후 실패.
- [ ] **MS-16 미션 청크 강제 로드와 해제** 🟡
  - 준비: MS-06 정의. 플레이어에서 200블록 떨어진 좌표로 `start_at`.
  - 절차: 앵커 좌표에서 `/forceload query` → 종료 후 다시 query.
  - 기대: 진행 중 loaded_areas 청크가 forced(인스턴스당 최대 1024, 전체 2048). 종료 후 해제, 원래 forceload였던 청크는 유지. 원거리에서도 스폰·판정 진행.
- [ ] **MS-17 participant_mode team** 🟢
  - 준비: 멀티 2인, `/team add t1` + 두 명 `/team join t1`. 샘플 participant_mode를 "team"으로 reload.
  - 절차: A가 `/pomkots:mission start A pomkotsmechs:samples/basic_sample`.
  - 기대: B에게도 HUD·라디오·컷씬 표시. participant_death=ignore라 B 사망 시 계속 진행.

### 미션 이벤트 타입
- [ ] **MS-18 mission_effect: sound / screen_shake / alert_overlay** 🔴
  - 준비: 이벤트 `{"id":"fx1","type":"pomkotsmechs:mission_effect","at_tick":20,"sound":{"id":"pomkotsmechs:se_alert"},"screen_shake":{"intensity":5,"duration_ticks":40},"alert_overlay":{}}` 추가.
  - 절차: 1인칭과 3인칭(F5)에서 각각 미션 시작.
  - 기대: 경보 SE(같은 차원만). 1인칭은 화면 흔들림, 3인칭은 HUD 흔들림. 전체화면 빨강(#FF1800, max_alpha 0.32) 펄스 100틱·주기 20틱·가장자리 페이드 5. 범위 밖 값(sound.volume 0~16 밖, pitch 0 이하 또는 4 초과, intensity 0 이하 또는 20 초과, duration_ticks 1~1200 밖, frequency 0 이하 또는 10 초과)이나 세 효과가 모두 없으면 reload는 성공하고, 이벤트 실행 때 채팅 없이 미션이 실패한다(서버 로그 "Mission … event … failed", 실패 콜백 실행, MissionEventRegistry.java:268-313).
- [ ] **MS-19 bgm set/unset** 🔴
  - 준비: `{"id":"bgm_set","at_tick":1,"type":"pomkotsmechs:bgm","action":"set","state":"battle_boss"}`, 이후 unset 이벤트(다른 `id`).
  - 절차: 바닐라 음악 재생 중 미션 시작.
  - 기대: 바닐라 음악 정지(MusicManagerMixin), 보스전 BGM 40틱 페이드인(볼륨 0.5). unset/종료 시 페이드아웃 후 바닐라 음악 재개.
- [ ] **MS-20 teleport_players** 🟡
  - 준비: 이벤트 teleport_players position 앵커+(0,0,20). 기체(pmvc01) 탑승/도보 두 경우.
  - 절차: 미션 시작.
  - 기대: 참가자 전원 지정 좌표로 이동, 탑승 중이면 탑승물째 이동하고 하차하지 않음.
- [ ] **MS-21 command 이벤트** 🟢
  - 준비: `{"id":"cmd1","type":"pomkotsmechs:command","at_tick":5,"command":"setblock ~ ~3 ~ minecraft:gold_block"}`.
  - 절차: 미션 시작.
  - 기대: 서버 소스(기본 권한 4, 출력 억제)로 앵커의 차원·위치에서 실행되어 앵커 3칸 위에 블록이 설치된다. `source:"owner"`면 소유자 위치 기준이고 소유자가 없으면 실패한다(MissionEventRegistry.java:1060-1076).
- [ ] **MS-22 position_marker** 🔴
  - 준비: 이벤트 position_marker group "p", position 앵커+(0,0,15), display_height 10, hostile true.
  - 절차: 미션 시작 후 주위를 둘러봄.
  - 기대: 해당 위치에 빨강 삼각 마커, 화면 밖이면 가장자리 화살표. display_height가 -128~256 밖이면 reload는 성공하고, 이벤트 실행 때 채팅 없이 미션이 실패한다(서버 로그만, MissionEventRegistry.java:1022-1025).
- [ ] **MS-23 spawn_piloted_mech (wingman)** 🔴
  - 준비: 이벤트 spawn_piloted_mech group "w", position 앵커+(4,0,0), pilot{license:"advanced",role:"wingman",master:"owner"}, mech{parts:{head,body,arms,legs,generator,booster 아이템 ID}}.
  - 절차: 미션 시작 후 이동.
  - 기대: 파일럿 탑승 기체 생성, owner 추종, 마커 녹색(0,210,105). `objective_entity:"mech"`이면 기체 isBroken도 tracked 사망으로 판정한다(기본값 `"pilot"`은 파일럿 기준, MissionEventRegistry.java:595-609, MissionConditionRegistry.java:191-199). 기본값에서 기체가 파손되면 파일럿이 어떻게 되는지는 1.20.1에서 먼저 실측해 기록.
- [ ] **MS-24 spawn_mech broken/locked** 🟡
  - 준비: 이벤트 spawn_mech group "m", mech{broken:true,locked:true,parts:{…}}.
  - 절차: 미션 시작 후 기체 우클릭.
  - 기대: 파손 상태 기체 생성, 잠금으로 탑승 불가. 종료 시 cleanup_policy에 따라 제거.
- [ ] **MS-25 activate_entities (보스 기동)** 🟡
  - 준비: 앵커 반경 40 안에 비활성 base_boss 계열 보스(MS-54 방식). 이벤트 `{"id":"wake","at_tick":1,"type":"pomkotsmechs:activate_entities","selector":{"base_class":"pomkotsmechs:base_boss","position":{"type":"anchor"},"radius":40},"group":"boss","activation_mode":"boot","on_failure":"restore"}`. 보스는 미션 밖에서 미리 배치한다(미션이 스폰한 보스는 복원 대상이 아님, MissionEventRegistry.java:764-845).
  - 절차: 미션 시작 → 일부러 실패.
  - 기대: 보스 기동 후 참가자에게 초기 헤이트 50. 실패 시 위치/비활성 상태 복원.
- [ ] **MS-26 spawn_transport_ship + 제어 + 도착/정지 조건** 🔴
  - 준비: 물길이 있는 맵. spawn_transport_ship group "ship", route.waypoints [{id:"a",…},{id:"b",…}], 다음 tick `transport_ship_control` move_to "b". success `transport_ship_reached` group "ship" waypoint "b", failure `transport_ship_stuck` ticks 200.
  - 절차: 미션 시작 / 다른 회차에서 경로를 블록으로 막음.
  - 기대: 수송선(12x6)이 수면을 따라 속도 0.35·선회 2°/틱 이동, 반경 4 이내 도착 시 성공. 막히면 200틱 후 실패. 파괴 시 destroy 애니메이션.
- [ ] **MS-27 elevator_control / gate_horizontal_control** 🔴
  - 준비: MS-61·MS-64 설치(ID "lift1", "gate1"). 이벤트 `{"id":"lift","at_tick":1,"type":"pomkotsmechs:elevator_control","action":"start","controller_id":"lift1"}`, `{"id":"gate","at_tick":1,"type":"pomkotsmechs:gate_horizontal_control","action":"toggle","controller_id":"gate1"}`.
  - 절차: 컨트롤러 청크가 로드된 상태에서 미션 시작.
  - 기대: 엘리베이터가 반대 끝으로 이동, 게이트가 하강→슬라이드→상승으로 열림. 컨트롤러가 미로드/ID 불일치면 "Elevator could not be started: lift1" 등으로 미션 실패.
- [ ] **MS-28 sequences · hud_progress(tracked_entity_health)** 🟢
  - 준비: MS-06 combat에 `hud_progress:{type:"tracked_entity_health",group:"g1"}`, `"sequences":[{"id":"low_hp","trigger":{"type":"pomkotsmechs:tracked_entity_health_below","group":"g1","ratio":0.5},"events":[{"id":"warn","after_ticks":0,"type":"pomkotsmechs:radio","message":"pomkotsmechs:samples/basic_welcome"}]}]`(시퀀스와 시퀀스 이벤트마다 `id` 필수, MissionDefinitionRegistry.java:255, 269).
  - 절차: 좀비 한 마리를 절반 이하 체력으로.
  - 기대: HUD "HP x / y" 표시, 50% 이하가 되는 순간(체력/최대 ≤ ratio, MissionConditionRegistry.java:104-109) 라디오가 1회만 재생.
- [ ] **MS-29 미션 엔티티 드롭 억제 / 탑승 플레이어 피격 무효** 🔴
  - 준비: MS-06 combat 단계, 플레이어는 기체 탑승.
  - 절차: 좀비 처치, 좀비에게 맞기.
  - 기대: 미션 태그 적은 루트/XP 없음(LivingEntityMixin). suppress_death_drops 보스도 드롭 없음. 탑승 중 플레이어 본체 피해 무효.

### 미션 HUD
- [ ] **MS-30 MissionObjectiveHud 레이아웃** 🔴
  - 준비: MS-05 실행.
  - 절차: 창 크기·GUI 배율 1~4 변경.
  - 기대: 우상단 고정, 스케일 0.8, 폭 190, 1행 "MISSION  <이름>", 2행 목표, 진행 + 남은 초. 5틱 간격 갱신. 배율 변경 시 잘림 없음.
- [ ] **MS-31 MissionPresentationHud 큐잉** 🔴
  - 준비: at_tick 10과 12에 mission_presentation 이벤트 2개(각 40틱).
  - 절차: 미션 시작.
  - 기대: 두 패널이 겹치지 않고 순서대로(진입/퇴장 6틱, 종료 직전 깜빡임), 각각 열림/닫힘 SE.
- [ ] **MS-32 대상 마커 숨김 조건** 🔴
  - 준비: MS-06 combat 단계.
  - 절차: `/pomkots:cutscene play_pos @s pomkotsmechs:samples/basic_orbit ~ ~ ~`.
  - 기대: 컷씬 중 마커 HUD 숨김, 종료 후 재표시. 아이템 엔티티·컷씬 카메라·hide 태그 엔티티에는 마커 없음.

## 라디오 통신
- [ ] **MS-33 /pomkots:radio play (queue)** 🔴
  - 준비: MS-01 완료.
  - 절차: `/pomkots:radio play @s pomkotsmechs:samples/basic_welcome` 2회 연속.
  - 기대: 진입 6틱 → 텍스트 60틱 → 퇴장 6틱, 두 번째 메시지가 큐에서 이어서 재생. 시작/종료 패널 SE. 패널 Z=1000으로 다른 HUD 위.
- [ ] **MS-34 replace / stop** 🔴
  - 준비: MS-33 재생 중.
  - 절차: `/pomkots:radio play @s pomkotsmechs:samples/basic_welcome replace` → `/pomkots:radio stop @s`.
  - 기대: replace: 큐 비우고 즉시 새 메시지(전환 4틱). stop: 깜빡임 8틱 후 닫힘. 권한 2 미만은 명령 불가.
- [ ] **MS-35 초상 texture / entity_model, duration clamp** 🔴
  - 준비: `radio/test/p.json`: portrait type "texture" 1개, "entity_model"(minecraft:zombie) 1개, text duration 10과 5000. 각 메시지에 `"id":"pomkotsmechs:test/p_texture"`, `"id":"pomkotsmechs:test/p_entity"`처럼 ID를 넣고 그 ID로 play한다(라디오 ID는 파일 경로가 아니라 `"id"` 값).
  - 절차: reload 후 각각 play.
  - 기대: 64px 영역에 텍스처/엔티티 모델 렌더. duration 20~1200 clamp(10→20, 5000→1200틱). texts 65개 이상이면 정의 오류.

## 컷씬
- [ ] **MS-36 play_pos orbit 컷씬** 🔴
  - 준비: MS-01 완료, F5 3인칭 상태.
  - 절차: `/pomkots:cutscene play_pos @s pomkotsmechs:samples/basic_orbit ~ ~ ~`.
  - 기대: 시작 페이드(in 10/hold 14) 후 1인칭 강제·카메라 전환, 반경 6/높이 2.5, 2°/틱으로 동→남→서→북 순서(위에서 북쪽을 위로 보면 시계 방향, `clockwise:false`) 60틱, 종료 페이드(6/2) 후 원래 F5 시점으로 복귀(회전 5틱 블렌드). 기체 HUD 숨김.
- [ ] **MS-37 play_entity 대상 소실 시 조기 종료** 🔴
  - 준비: `/summon minecraft:pig ~5 ~ ~ {NoAI:1b,Tags:["cs"]}`.
  - 절차: `/pomkots:cutscene play_entity @s pomkotsmechs:samples/basic_orbit @e[tag=cs,limit=1]` 직후 `/kill @e[tag=cs]`.
  - 기대: 돼지 중심 회전 중 대상이 사라지면 즉시 종료·시점 복귀, cutscene_camera 엔티티 잔존 없음.
- [ ] **MS-38 linear_sessions / approach 계열** 🔴
  - 준비: `cutscenes/test/*.json`: linear_sessions(세션 2개, look_mode fixed/track), aerial_approach, direct_approach, direct_approach_orbit.
  - 절차: reload 후 각 ID를 play_entity로 재생.
  - 기대: 세션 전환 시 짧은 페이드(5/4), 타입별 경로 정상. 세션 33개 이상·총 12000틱 초과는 로드 오류.
- [ ] **MS-39 멀티 시청자** 🔴
  - 준비: 멀티 2인.
  - 절차: `/pomkots:cutscene play_pos @a pomkotsmechs:samples/basic_orbit ~ ~ ~`.
  - 기대: 두 클라이언트 모두 시청 후 각자 원래 시점 복귀, 종료 시 각자 최종 yaw/pitch 적용.

## 레이드·이벤트 엔티티

### /pomkots:raidstart
- [ ] **MS-40 survive 레이드** 🔴
  - 준비: 넓은 평지, 서바이벌.
  - 절차: `/pomkots:raidstart raid_survival_01 "say WIN" "say LOSE"`.
  - 기대: raid_controller 생성, 5틱 타이틀 "Survive 1 minute", 보스바 2개("Survive 1 minute | Time: 60sec" 파랑, "Target HP: n/m" 녹색), BGM battle_boss, 20·600틱 스폰. 1200틱 생존 시 "Mission Complete!!" + "WIN". 컨트롤러가 플레이어를 따라감.
- [ ] **MS-41 defense 레이드(코어스톤)** 🔴
  - 준비: `/setblock ~5 ~ ~ pomkotsmechs:corestone`.
  - 절차: `/pomkots:raidstart raid_01 "say WIN" "say LOSE"` 후 같은 명령 재실행.
  - 기대: "Raid Started", 코어스톤 위치에 raid_objective(12x16, 체력 500, 받는 피해 1/5), 적이 목표 공격, BGM battle_raid. 재실행: "Another raid is active now.". 코어스톤 없으면 "No nearby block of type … found.". 목표 파괴 시 "Mission Failed..." + LOSE.
- [ ] **MS-42 정의 없는 레이드·owner 사망** 🟢
  - 준비: MS-40 진행 중.
  - 절차: ① `/pomkots:raidstart nope a b` ② 레이드 중 `/kill @s`.
  - 기대: ① "Undefined raid: nope". ② "Mission Failed..." + 부제 "レイドオーナーが消失", LOSE 실행, 스폰 몹 제거, 보스바 소멸.
- [ ] **MS-43 레이드 보스바·BGM 가시 범위** 🔴
  - 준비: 멀티 2인, A가 MS-40 실행.
  - 절차: B가 멀리서 접근 후 이탈.
  - 기대: 컨트롤러가 B의 추적 범위에 들어오면 보스바+레이드 BGM, 벗어나면 보스바 제거·BGM 강제 해제.

### 이벤트 엔티티 단독
- [ ] **MS-44 defense_shelter / transport_ship / raid_objective 소환** 🔴
  - 준비: -
  - 절차: `/summon pomkotsmechs:defense_shelter ~ ~ ~10 {Rotation:[90f,0f]}`, `/summon pomkotsmechs:transport_ship ~ ~ ~`(물 위), `/summon pomkotsmechs:raid_objective ~ ~ ~5` 후 각각 공격.
  - 기대: 셸터: 90° 고정, 회전 반영 10x11x2 충돌박스, 밀리지 않음, 체력 256 소진 시 break 애니. 수송선: 체력 3048, 정지 상태. 목표: 위치 고정, 넉백·폭발 무시, 피해 1/5.

## PomkotsCube(보물상자) 계열
- [ ] **MS-45 Blue 큐브 루트·리필** 🔴
  - 준비: `/setblock ~2 ~ ~ pomkotsmechs:pomkotscube{LootTable:"minecraft:chests/simple_dungeon"}`.
  - 절차: 열어서 내용 꺼냄 → `/time add 24000` → 다시 열기.
  - 기대: 처음 열 때 루트 생성 후 스택 정리(셔플). dayTime 24000 경과 후 비우고 같은 테이블로 리필, 기본 모드 복귀. 서바이벌에서 파괴 불가.
- [ ] **MS-46 웅크리기+우클릭 모드 순환** 🟡
  - 준비: MS-45 큐브.
  - 절차: Shift+우클릭 4회(서바이벌 비OP로도).
  - 기대: BLUE→YELLOW→RED→PURPLE→BLUE 외형 변경. 권한 없는 플레이어도 순환 가능(기준선 메모).
- [ ] **MS-47 Yellow 큐브 → sweep 레이드 → 성공 시 Blue 전환** 🔴
  - 준비: 닫힌 실내에 `/setblock ~3 ~ ~ pomkotsmechs:pomkotscube_yellow{LootTable:"pomkotsmechs:pomkotscube/scattered/loot_yellow_mini",pomkotsmechsCubeMode:1}`.
  - 절차: 우클릭 → 나온 몹 5마리 전멸.
  - 기대: openfail 애니 → 10틱 노란 alert → 50틱 후 "Sweep Mission", 보스바 "Target Monsters: n/5". 전멸 시 "Mission Complete!!", 업적 raid_01, 큐브 `pomkotsmechsCubeMode` 0(Blue)로 바뀌어 열면 루트. 2400틱 초과 시 실패.
- [ ] **MS-48 Red 큐브 키 요구** 🔴
  - 준비: `/setblock ~3 ~ ~ pomkotsmechs:pomkotscube_red{LootTable:"pomkotsmechs:pomkotscube/scattered/loot_red",pomkotsmechsCubeMode:2}`, `/give @s pomkotsmechs:cubekey 2`.
  - 절차: ① 맨손 우클릭 ② cubekey 들고 우클릭.
  - 기대: ① "The cube is locked... Need to get a Cube Key(red)." ② 키 1개 소모(설정 debugModeEnabled면 미소모), 빨강 alertred 후 boss 레이드(bossbox).
- [ ] **MS-49 Purple 큐브 키 요구** 🔴
  - 준비: `…pomkotscube_purple{LootTable:"pomkotsmechs:pomkotscube/scattered/loot_yellow",pomkotsmechsCubeMode:3}`, `/give @s pomkotsmechs:cubekey_purple`.
  - 절차: 맨손 → 키 들고 우클릭.
  - 기대: 맨손: "…Need to get a Cube Key(purple)." 키: 항상 1개 소모 후 레이드.
- [ ] **MS-50 activate 타입: 주변 비활성 보스 필요** 🔴
  - 준비: `…pomkotscube_red{LootTable:"pomkotsmechs:pomkotscube/scattered/loot_red_activate",pomkotsmechsCubeMode:2}`. 보스 없음 → 이후 MS-54로 비활성 보스 배치.
  - 절차: cubekey 들고 우클릭(보스 없음/있음).
  - 기대: 없음: "No bosses around chest..." 키 미소모. 있음: 보스 boot, "Boss Awaken!", 1200틱 안에 처치 못 하면 `pomkots:reset_boss_pos`로 보스 위치 복원.
- [ ] **MS-51 미션 타입 큐브(chest.json mission)** 🔴
  - 준비: `config/pomkotsmechs/missions/yellow_cube_normal.json` 작성(샘플 복사) 후 reload. `…pomkotscube_red{LootTable:"pomkotsmechs:pomkotscube/test/phase_d_yellow_normal",pomkotsmechsCubeMode:2}`.
  - 절차: cubekey 들고 우클릭 후 완료까지 대기.
  - 기대: 큐브 위치를 앵커로 미션 시작, 성공 시 큐브 Blue 전환·활성 미션 해제. 정의 파일이 없으면 시작 안 됨(기준선 메모).
- [ ] **MS-52 Personal Pomkots Cube 소유자·스패너 회수** 🔴
  - 준비: `/give @s pomkotsmechs:personal_pomkots_cube`, `/give @s pomkotsmechs:pomkots_spanner`. 멀티 2인.
  - 절차: A 설치·보관 → B 우클릭 → A 스패너 우클릭 → 재설치.
  - 기대: 54칸. B: "Only the owner can use this Personal Pomkots Cube." A: ANVIL_BREAK 소리와 함께 내용 보존 아이템으로 회수, 스패너 내구도 1 감소. 재설치 시 내용 유지.

## 기믹 블록
- [ ] **MS-53 Entity Spawner** 🔴
  - 준비: `/setblock ~ ~ ~5 pomkotsmechs:entity_spawner{pomkotsmechsTargetEntityTypeID:"pomkotsmechs:pms02",pomkotsmechsHealthModifier:2.0f,pomkotsmechsLastSpawnDay:-1L}`.
  - 절차: 설치 후 대기 → 몹 처치 → `/time add 24000` → 대기.
  - 기대: 로드 직후 1회 소환(체력 2배), 200틱마다 체크해 SpawnIntervalDays(1) 경과 후 재소환, 플레이어가 MaxDistance 400 밖이면 미소환. pomkotsmechs 외 ID는 무시. 파괴 불가.
- [ ] **MS-54 Entity Spawner 보스 비활성 소환** 🔴
  - 준비: `…entity_spawner{pomkotsmechsTargetEntityTypeID:"<base_boss 계열 보스 ID>",pomkotsmechsActivateBoss:0b,pomkotsmechsLastSpawnDay:-1L}`.
  - 절차: 설치 후 접근.
  - 기대: 보스가 비활성 상태로 대기, 접근해도 공격 안 함. MS-25·MS-50 준비물.
- [ ] **MS-55 Custom Spawner** 🔴
  - 준비: `/setblock ~ ~ ~5 pomkotsmechs:custom_spawner{pomkotsmechsMaxMobs:4,pomkotsmechsSpawnInterval:100,pomkotsmechsMaxHops:10,pomkotsmechsSpawnSpaceX:1,pomkotsmechsSpawnSpaceY:2,pomkotsmechsSpawnSpaceZ:1,pomkotsmechsMobTypes:[{type:"minecraft:zombie",weight:1}]}`.
  - 절차: 10초 이상 대기 후 수 세기.
  - 기대: 주변 공기 공간(최대 10홉)에 좀비 생성, 최대 4마리 유지. 공간이 없으면 블록 위치에 소환.
- [ ] **MS-56 Structure Spawner** 🔴
  - 준비: `/setblock ~ ~ ~8 pomkotsmechs:structure_spawner{pomkotsmechsStructureId:"minecraft:igloo/top"}`.
  - 절차: 설치 후 관찰 → 월드 재접속.
  - 기대: 구조물 템플릿 배치. 블록은 파괴 가능(강도 2.5). 재접속 때 다시 배치됨(기준선 메모).
- [ ] **MS-57 Command Executor** 🔴
  - 준비: `/setblock ~ ~ ~3 pomkotsmechs:command_executor{pomkotsmechsCommandExecutorCommand:"say hello"}`.
  - 절차: 설치 직후 관찰.
  - 기대: 권한 2로 1회 실행(채팅 "hello") 후 블록 스스로 제거.
- [ ] **MS-58 Place Holder · 맵 편집 게임룰** 🟢
  - 준비: `/gamerule pomkotsmechs:map_edit_mode true`(1.20.1: `pomkotsmechsMapEditMode`) → `/setblock ~ ~ ~2 pomkotsmechs:place_holder`.
  - 절차: 게임룰을 false로 변경.
  - 기대: true 동안 유지, false 직후 tick에서 스스로 제거. true 동안 Entity Spawner·Arena Controller/Gate·Asset Anchor 자동 동작도 정지.
- [ ] **MS-59 Pomkots Lever (명령 + 컷씬)** 🔴
  - 준비: `/setblock ~ ~ ~2 pomkotsmechs:pomkotslever{pomkotsmechsCommand:"say lever",pomkotsmechsCutscene:{id:"pomkotsmechs:samples/basic_orbit",target_offset:{x:0,y:2,z:0},command_delay_ticks:40}}`.
  - 절차: 레버 우클릭.
  - 기대: 레버 애니("lever" 키프레임에서 파일벙커 SE 0.5 + 스파크), 레버+2 기준 궤도 컷씬, 40틱 뒤 "lever" 출력(권한 2).
- [ ] **MS-60 기체 폭발에 대한 파괴 불가 블록** 🟡
  - 준비: 큐브·앵커·컨트롤러류 블록과 일반 블록을 섞어 배치.
  - 절차: 기체 무기 폭발을 근처에 맞춤.
  - 기대: 일반 블록만 파괴·드롭, PomkotsUnbreakableBlock 대상 블록(레버는 BE에 인터페이스)은 남음.

## 엘리베이터·게이트
- [ ] **MS-61 Generic Elevator 컨트롤러 페어 + 레드스톤** 🔴
  - 준비: `/setblock X Y Z pomkotsmechs:elevator_controller{pomkotsmechsElevatorControllerId:"lift1",pomkotsmechsElevatorEndpoint:"start"}`, `/setblock X Y+20 Z …{…ControllerId:"lift1",pomkotsmechsElevatorEndpoint:"end"}`, 각 컨트롤러 옆 버튼.
  - 절차: 1초 대기 후 플랫폼에 올라 버튼 누름 → 반대쪽 버튼.
  - 기대: start +1에 6.5x0.5 generic_elevator 생성. 레드스톤 상승 엣지에 이동, 출발/도착 se_elevator(피치 0.7), 속도 0.35/틱, 탑승자가 함께 이동하고 빠지지 않음. 반대쪽 버튼으로 복귀.
- [ ] **MS-62 일반 플랫폼 기체 자동 출발** 🔴
  - 준비: MS-61 엘리베이터, pmvc01 탑승.
  - 절차: 정지한 플랫폼에 기체로 올라감 → 내려갔다 다시 올라감.
  - 기대: 조종 중인 정상 기체가 올라가면 자동 출발(middle/large는 없음). 내려갔다 다시 오기 전까지 재출발 안 함.
- [ ] **MS-63 Middle/Large 엘리베이터 변형·재접속** 🔴
  - 준비: MS-61와 같되 `pomkotsmechsElevatorType:"middle"` / `"large"`.
  - 절차: 버튼으로 이동 → 월드 재접속 후 다시 버튼.
  - 기대: elevator_middle / elevator_large로 생성, 중심 오프셋 반영. 엔티티는 저장되지 않으므로 재접속 후 컨트롤러가 재생성.
- [ ] **MS-64 Horizontal Gate** 🔴
  - 준비: `/setblock ~ ~ ~ pomkotsmechs:gate_horizontal_controller{pomkotsmechsGateControllerId:"gate1",pomkotsmechsGateSlideOffset:{X:16,Y:0,Z:0}}` + 버튼.
  - 절차: 버튼 2회.
  - 기대: 16x1 gate_horizontal이 하강(1)→슬라이드(0.35/틱)→상승으로 열리고, 다시 누르면 닫힘. 시작/완료 SE. 위의 엔티티는 운반 안 함. SlideOffset 0이면 생성 안 함.
- [ ] **MS-65 클라이언트 탑승 보정(ElevatorCollisionMixin·ClientElevatorRider)** 🔴
  - 준비: 전용 서버, 지연 100ms 이상 권장.
  - 절차: MS-61 플랫폼 위에서 걷기·점프하며 이동.
  - 기대: 이동 중 플랫폼을 뚫고 떨어지거나 튀지 않고, 점프 후 정상 착지.

## 아레나

### 설치·접수
- [ ] **MS-66 아레나 레이아웃 구성** 🔴
  - 준비: 컨트롤러 기준 반경 300(높이 -16~+40) 안에 `arena_controller` 1, `arena_gate` 2, `arena_battlefield_anchor` 1, `arena_teleport_block` 1(아이템 ID `arena_teleport`). 각 게이트에 `/data merge block <gate 좌표> {pomkotsmechsDstX:0,pomkotsmechsDstY:20,pomkotsmechsDstZ:0}`(엘리베이터 도착 상대좌표).
  - 절차: 설치 후 10초(200틱) 대기.
  - 기대: 컨트롤러 +1에 arena_receptionist NPC 자동 생성(플레이어를 바라봄), 각 게이트 +1.2에 elevator(6.5폭) 생성·게이트 방향 고정. 블록 모두 파괴 불가. 맵편집 게임룰 true면 생성 안 함.
- [ ] **MS-67 접수 화면·랭킹 표시** 🔴
  - 준비: MS-66 완료.
  - 절차: 접수원 우클릭, 랭킹 스크롤.
  - 기대: "Arena Reception" 화면(Ranking/Profile 탭, 우측 인벤토리). 기본 NPC 5명이 레이팅 내림차순(Elder 1500, John Do 1300, Alex 900, Steve 500, Yuta 10). 오프라인·자기 자신 카드는 선택 불가.
- [ ] **MS-68 프로필 등록(Datapad)** 🔴
  - 준비: pmvc01 기체를 근처에 두고, 그 기체의 keycard를 넣은 `pomkots_datapad` 소지.
  - 절차: Profile 탭 → Display Name/Comment 입력 → 좌측 슬롯에 Datapad → Save.
  - 기대: Datapad 반환, 업적 arena_register, 랭킹에 본인(레이팅 0). Datapad 없음: "Set your Pomkots Data Pad to the slot", 키카드 없음: "No mech data is registered in your Data Pad", 기체가 멀면: "Bring mech near by".
- [ ] **MS-69 프로필 갱신·삭제** 🔴
  - 준비: MS-68 완료.
  - 절차: ① 이름만 바꿔 Save ② Datapad 넣고 Remove ③ Datapad 없이 Remove.
  - 기대: ① 이름 갱신(Datapad 불필요). ② 랭킹에서 제거, Datapad 등록 정보 삭제. ③ "Set your Data Pad to remove". 화면을 닫으면 슬롯의 Datapad는 반환/드롭.
- [ ] **MS-70 매치 시작 오류 메시지** 🟢
  - 준비: MS-68 완료, 레이아웃 일부를 뺀 상태.
  - 절차: 상대 선택 → Rank Match. 텔레포트 블록 제거 / 게이트 1개 제거 / 앵커 제거 / 매치 진행 중 각각.
  - 기대: "Arena Teleport Block not found", "Arena Gate Block not found", "Arena Battle Filed Anchor Block not found", "Arena is currently in use.". 미등록이면 Rank/Free 버튼 비활성.

### 매치 엔드투엔드
- [ ] **MS-71 [E2E] NPC 상대 랭크 매치 1회(승리)** 🔴
  - 준비: MS-66·MS-68 완료, 서바이벌, 등록한 pmvc01에 탑승. 상대 Yuta(10).
  - 절차: 접수원 → Yuta 카드 선택 → Rank Match → 게이트 A 엘리베이터 위로 기체 이동(2블록 이내) → 대기 → 전투에서 상대 격파(단축 시 `/kill @e[type=pomkotsmechs:mech_pilot]`) → 결과 화면에서 보상 회수.
  - 기대: WAIT: "Move To Gate", 코인 SE, 보스바 "Time Left" 180초, 게이트 B +1에 NPC 파일럿+기체. 접근 시 기체가 엘리베이터에 자동 탑승(SE_GASHAN)·체력/소모품 보급. TRANSPORT 3.5초: 양쪽 엘리베이터 이동. OPENING 10초: 카메라가 상대에게 접근→후퇴→120° 선회, 함성, "Rank 5"+"Yuta", 5초 "Bobrot Mk.2", 8초 페이드(20/20/15)+"Get Ready?", 10초 "Fight!". BATTLE: 저항 X 200초, 보스전 BGM, 180초 바. 승리 → VICTORY 6초 "Winner", 페이드. RETURNING: NPC·기체 제거, 게이트 A+2로 귀환, 저항 해제. FINISHED: 결과 화면 녹색 "VICTORY", Rating 0→33, Wins 0→1, Rank D→D, 보상 pom_coin 33개 + 승리 회로 1개, 업적 arena_rank_d. 재조회 시 Yuta 0.
- [ ] **MS-72 결과 화면 보상 미회수** 🔴
  - 준비: MS-71 결과 화면.
  - 절차: 보상을 꺼내지 않고 ESC.
  - 기대: 보상 슬롯 아이템이 반환되지 않고 사라짐(현행, 기준선 메모). 패배 시에도 코인 최소 1개.
- [ ] **MS-73 엔트리 시간 초과 취소** 🟢
  - 준비: MS-71 준비.
  - 절차: Rank Match 후 게이트로 가지 않고 180초 대기.
  - 기대: "Entry timeout." 사유로 취소, NPC 제거, 엘리베이터 재생성, 보스바 제거, 레이팅 변동 없음.
- [ ] **MS-74 무승부(Double KO / 시간 초과)** 🟡
  - 준비: MS-71 전투 단계.
  - 절차: ① 양쪽 파일럿을 동시에 kill ② 180초 교전 회피.
  - 기대: SE_ARENA_END + 페이드 10/10/10 → "Draw" → 결과 화면 노랑 "DRAW", Draws +1.
- [ ] **MS-75 플레이어 대 플레이어(수락·거절·귀환)** 🔴
  - 준비: 멀티 2인 모두 등록, B는 다른 장소에서 기체 탑승 + Datapad 소지.
  - 절차: A가 B 선택 → Rank Match → B는 Datapad로 아레나 화면 열기 → Teleport. 다른 회차에 Decline. 경기 후 B가 Return.
  - 기대: B: "New Challenger"/"Check Arena by data pad", 배지 붙은 Teleport/Decline. Teleport: 기체째 텔레포트 블록 위치로(원위치 기록). Decline: "Declined from opponent"로 취소. Return: 원위치 복귀. 미탑승 시 "Ride a mech before teleport".
- [ ] **MS-76 상대 플레이어 측 연출(현행 버그 유지 확인)** 🟡
  - 준비: MS-75 매치 진행.
  - 절차: B(상대) 화면에서 OPENING~BATTLE 관찰.
  - 기대: B는 함성/시작/종료 SE를 듣지 못하고 전투 중 저항·BGM 미적용(기준선 메모). 포팅 후 동일해야 회귀 없음, 고쳤다면 별도 기록.
- [ ] **MS-77 서버 재시작: 매치 취소·데이터 유지** 🔴
  - 준비: 전용 서버, MS-71 WAIT 단계.
  - 절차: `/stop` → 재기동 → 접수원 확인.
  - 기대: 재기동 시 활성 매치 취소, 랭킹/전적은 `data/pomkotsmechs_mech_arena.dat`에서 복원.
- [ ] **MS-78 랭크 경계·K값·랭크 보상** 🟢
  - 준비: MS-71 반복 또는 상위 NPC 상대.
  - 절차: 레이팅이 300/600/900/1200/1400을 넘을 때 결과 화면 확인.
  - 기대: D→C(≥300)→B(≥600)→A(≥900)→S(≥1200)→SS(≥1400), 업적 arena_rank_c/b/a/s. 20전 이상은 K=32, 레이팅 하한 0. 랭크 보상 코인 C4/B8/A16/S24/SS32.
- [ ] **MS-79 Datapad 아레나 모드 화면** 🔴
  - 준비: Datapad 소지.
  - 절차: Datapad 사용 → 아레나 메뉴.
  - 기대: arena "default" 랭킹이 Profile 탭 없이 열리고 Rank/Free 버튼 비활성, Teleport/Decline/Return 버튼과 툴팁("Accept the challenge and teleport to the arena" 등).
- [ ] **MS-80 랭킹 실시간 갱신** 🔴
  - 준비: 멀티 2인, A는 접수 화면을 열어 둠.
  - 절차: B가 프로필 저장/삭제.
  - 기대: 닫지 않아도 A 화면의 랭킹 갱신(arr 패킷, 같은 arenaId일 때만).

## 스캔
- [ ] **MS-81 기체 LOCK 키 스캔 펄스** 🔴
  - 준비: pmvc01 탑승(하드락 회로 미장착), 주변에 pms/pmt 계열 적, 반경 64 안에 색이 다른 큐브 몇 개.
  - 절차: LOCK 키(기본 U) 1회 → 쿨타임 중 재입력.
  - 기대: scan_pulse가 60틱 동안 반경 64까지 돔 확장(se_scan2), 파면이 닿은 적·기체가 벽 너머 발광(팀색 0x40FF80, 자기 기체 제외) 100틱, 큐브는 벽 너머 와이어 박스(파랑 0,0.8,1 / 노랑 / 빨강 / 보라). 쿨타임 중 재발동 없음.
- [ ] **MS-82 스캔 가시성(OWNER)·대상 태그** 🔴
  - 준비: 멀티 2인, A만 스캔.
  - 절차: B 화면 관찰. `pomkotsmechs:scan_targets` 엔티티 태그에 없는 몹(좀비)도 주변에 둠.
  - 기대: B에게는 돔·하이라이트 없음. 좀비는 하이라이트 안 됨(태그 + pmvc01만 대상).

## 에셋 마이그레이션
- [ ] **MS-83 Asset Anchor small_structure 마이그레이션** 🔴
  - 준비: 월드 데이터팩으로 `data/pomkotsmechs/assets.json`을 덮어써 asset(id "t1", type small_structure, latest_version 1, structure_id "minecraft:igloo/top"; 필드명은 PomkotsDataPack.AssetDefinition 기준) 추가. `/setblock ~ ~ ~5 pomkotsmechs:asset_anchor{pomkotsmechsAssetId:"t1",pomkotsmechsAssetVersion:0}`.
  - 절차: 설치 후 1틱 대기 → `/data get block ~ ~ ~5`.
  - 기대: 앵커 +1에 구조물 배치, AssetVersion 1로 갱신, 로그 "[Asset] Check t1 v0". 재로드 시 재배치 없음. 맵편집 게임룰 true면 검사 안 함.

## 사운드·화면 연출
- [ ] **MS-84 인트로 내레이션(서바이벌 연동)** 🔴
  - 준비: 설정 survivalModeEnabled=true, 새 월드.
  - 절차: 첫 접속 → 로그아웃 → 재접속(스코어 `pomkots.mp`=0) → 인트로 중 ESC.
  - 기대: 첫 접속은 스코어만 0으로 생성, 재접속 시 검은 화면 내레이션(intro_01~04 이미지, 문장 페이드). 10틱에 opening BGM, 종료/ESC 시 화면 닫히고 BGM ruin_city. Fabric/Forge 모두.
- [ ] **MS-85 서버 BGM 트래커** 🟡
  - 준비: survivalModeEnabled=false.
  - 절차: MS-40 시작/종료 동안 BGM 관찰.
  - 기대: 강제 BGM(battle_*)만 재생, 해제 시 NONE으로 바닐라 음악 재개. survival ON이면 100틱마다 상태 재계산.
- [ ] **MS-86 화면 페이드(gsf)** 🔴
  - 준비: MS-71 또는 MS-36.
  - 절차: 페이드 구간 관찰, GUI 배율 변경.
  - 기대: 검정 전체화면이 in→hold→out(예: 20/20/15틱)으로 부드럽게 변하고 종료 후 잔상 없음. 배율과 무관하게 전체를 덮음.
- [ ] **MS-87 효과음·BGM 등록** 🟡
  - 준비: -
  - 절차: `/playsound pomkotsmechs:se_elevator master @s` 등: se_cheers, se_arena_start, se_arena_end, se_scan1, se_scan2, se_panel_open, se_panel_close, se_coin, se_alert, BGM title, opening, ruin_city, ruin_scattered, battle_boss, battle_raid, field_a.
  - 기대: 모두 재생(sounds.json 키·ogg 누락 없음). se_elevator/se_scan1은 고정 거리 128.

## 보강: 미션 DSL·컷씬·라디오 세부 (MS-88~MS-131)

> 2026-12-16 검증에서 추가. 코드가 읽는 미션 정의 JSON 키 253개 중 98개, 컷씬·라디오 옵션 일부가 MS-01~MS-87에 없어서 보강했다.
> 범위: MS-01~MS-87에서 다루지 않은 미션 DSL 키·값, 컷씬·라디오 세부 옵션, 아레나·레이드·상인·터렛·레이더의 남은 분기.
> 픽스처: 테스트마다 정의 파일이 `fixtures/` 아래에 있다. 복사 위치·reload·시작 명령은 `fixtures/README.md`에 정리했다. 미션·컷씬 ID는 `pomkotsmechs:test/<파일명>`이고, 라디오 ID는 파일 경로가 아니라 파일 안 `"id"` 값이다(radio/RadioMessageRegistry.java:44-48, 72). 정의는 `/pomkots:mission reload`로만 반영되며 활성 미션이 있으면 거부된다(config/definition/PomkotsDefinitionManager.java:59-66).
> 공통 준비: 크리에이티브 싱글월드(치트 ON, OP 4), 넓은 슈퍼플랫. `/gamerule doMobSpawning false`(26.3: `/gamerule spawn_mobs false`), `/gamerule doDaylightCycle false`(26.3: `/gamerule advance_time false`). 따로 적지 않으면 `/pomkots:mission start @s <ID>`로 시작하고, 발이 있는 블록 위치가 앵커가 된다(command/PomkotsCommands.java:425-432).
> 결과 판정: 모든 미션 픽스처의 콜백은 `say MS-xx result=${result}`다. 콜백은 소유자 명령 소스(권한 4, 출력 억제)로 실행되므로 채팅에 "[<이름>] MS-xx result=success|failure|aborted"가 나온다(mission/runtime/MissionManager.java:661-682). 미션 결과 자체를 알리는 채팅은 없다(notifyResult 본문 주석, MissionManager.java:684-693).
> 이벤트 데이터(위치, 수치 범위, 엔티티 ID 등)는 로드 때 검사하지 않는다. 실행 중 오류는 두 갈래다. 위치 해석 실패·loaded_areas 이탈·보스 없음 같은 "예상된 실패"는 참가자에게 채팅으로 알린 뒤 실패하고, 그 밖의 예외는 서버 로그 "Mission <uuid> event <id> failed"만 남기고 실패한다(MissionManager.java:385-396). 아래에서 "조용한 실패"는 후자를 뜻한다.
> 26.3: 엔티티 NBT(`/summon … {…}`, `/data`)는 SNBT 문법이 유지되지만 저장 API가 바뀌므로 값이 실제로 읽히는지까지 확인한다. `/give`로 NBT를 넣는 단계는 없다.

## 미션 DSL: 조건·콜백·설정

- [ ] **MS-88 조건 조합(any_of·all_of·not 단일 condition)과 display_name·noop** 🟡
  - 준비: `fixtures/missions/test/ms088_conditions.json`을 복사하고 reload. 인벤토리에 다이아몬드가 없게 한다.
  - 절차: ① start 후 5초 대기(1단계 "any"). ② 2단계 "all"이 시작되면 바로 `/give @s minecraft:diamond`. ③ 3단계 "not"에서 다이아몬드를 모두 버린다(Q). ④ 부정 확인: 같은 파일을 `ms088_conditions_bad.json`으로 복사하고 첫 단계 success의 `"conditions"` 배열을 지운 뒤 reload. 확인 후 사본을 지우고 다시 reload.
  - 기대: HUD 미션명이 금색 "MS-88 조건 조합"(display_name은 Component JSON, mission/definition/MissionDefinitionRegistry.java:99). 0틱의 noop 이벤트는 아무 일도 하지 않고 오류도 없다. ① 다이아몬드가 없어도 elapsed_time 100틱에 2단계로 넘어간다(any_of). ② 60틱 경과와 다이아몬드 소지가 모두 참이 되는 시점에 3단계로 넘어간다(all_of). ③ `not`은 `"conditions"` 배열 대신 `"condition"` 단일 객체도 받는다(MissionDefinitionRegistry.java:293-329). 다 버리는 순간 성공, "MS-88 result=success". ④ "Definition reload failed; previous definitions remain active: Failed to load mission definition pomkotsmechs:test/ms088_conditions_bad from …"(command/PomkotsCommands.java:492-513, MissionDefinitionRegistry.java:67). 기존 정의는 그대로 남는다.
- [ ] **MS-89 owner_dead 조건과 owner_death=ignore** 🟢
  - 준비: `fixtures/missions/test/ms089_owner_dead.json`. `/gamemode survival`.
  - 절차: start → `/kill @s` → 사망 화면에서 5초 뒤 리스폰. 대조: 사본에서 `"settings"`를 지워(기본 owner_death=fail) 같은 절차.
  - 기대: owner_death=ignore라 사망으로 실패하지 않고(MissionManager.java:329), 소유자가 온라인이면서 살아 있지 않은 동안 owner_dead가 참이 되어 바로 성공한다(mission/event/MissionConditionRegistry.java:39). 소유자가 온라인이므로 콜백은 보류되지 않고 리스폰 전에 "MS-89 result=success"가 보인다. 대조 사본은 같은 틱에 소유자 사망 실패가 먼저 판정되어 "result=failure".
- [ ] **MS-90 owner_offline 조건과 owner_disconnect=suspend** 🟡
  - 준비: 전용 서버와 클라이언트 A(소유자). 싱글월드는 접속 종료가 곧 서버 종료라 확인할 수 없다. `fixtures/missions/test/ms090_owner_offline.json`, `ms090b_suspend_timer.json`.
  - 절차: ① `/pomkots:mission start A pomkotsmechs:test/ms090_owner_offline` → A 접속 종료 → 10초 뒤 재접속. ② `/pomkots:mission start A pomkotsmechs:test/ms090b_suspend_timer` → 바로 접속 종료 → 30초 뒤 재접속.
  - 기대: ① A가 나가면 owner_offline(소유자 없음)이 참이 되어 성공(MissionConditionRegistry.java:40). 콜백은 서버 로그 "Deferred mission callback … until owner A logs in"과 함께 보류되었다가 재접속 직후 "[A] MS-90 result=success"(MissionManager.java:157-166, 656). ② suspend는 접속 종료 때 아무것도 하지 않는다(MissionManager.java:181은 fail만 종료 처리, 325도 fail만 검사). 그래서 타이머가 계속 흘러 400틱(20초)에 시간 제한 실패. 재접속하면 HUD가 없고 보류 콜백 "MS-90b result=failure"가 나온다. 이름과 달리 ignore와 같은 동작(기준선 메모).
- [ ] **MS-91 tracked_entity_dead·entity_dead·all_tracked_entities_dead** 🟢
  - 준비: `fixtures/missions/test/ms091_entity_dead.json`(단계마다 NoAI 돼지 3마리).
  - 절차: 1·2단계는 1마리만 처치. 3단계는 1마리씩 처치하며 HUD를 본다.
  - 기대: 1단계(tracked_entity_dead): 1마리 처치 즉시 다음 단계(유예 0, MissionManager.java:500-504). cleanup_tracked_entities true라 남은 2마리가 그 자리에서 사라진다(MissionManager.java:548-549). 2단계(별칭 entity_dead): 같은 동작(MissionConditionRegistry.java:46-47, 83-87). 3단계: HUD "TARGETS 3"→"2"→"1"로 줄고, 마지막 처치 후 약 20틱 유예 뒤 "MS-91 result=success". 1·2단계에는 HUD 진행 표시가 없다(tracked_entity_dead는 HUD 대상 아님, MissionManager.java:721-765).
- [ ] **MS-92 player_has_item: count·target·mode·방어구·보조손·미등록 아이템** 🟡
  - 준비: 멀티 2인(A 소유자, B). `/team add ms`, `/team join ms A B`. `fixtures/missions/test/ms092_has_item.json`. 두 사람 모두 `/clear`.
  - 절차: A가 start. ① `/give A minecraft:emerald 2` → 5초 관찰 → `/item replace entity A weapon.offhand with minecraft:emerald 1`. ② `/give B minecraft:gold_ingot`. ③ `/item replace entity A armor.head with minecraft:iron_helmet` → 5초 관찰 → B에게도 같은 명령. ④ 5초 대기.
  - 기대: participant_mode team이라 같은 팀 접속자 B도 참가자(mission/support/MissionParticipantResolver.java:14-22). ① 주 인벤토리 2개로는 진행되지 않고, 보조손 1개를 더해 3개가 되는 순간 진행(주 인벤토리·방어구·보조손 합산, MissionConditionRegistry.java:275-281). ② target participants + mode any: B 한 명만 가져도 진행. ③ mode all: A만 착용했을 때는 대기, B까지 착용하면 진행. ④ 등록되지 않은 `pomkotsmechs:no_such_item`은 로드 오류가 아니라 항상 거짓(264-266행)이라 5초 뒤 time_limit_result success로 진행, "MS-92 result=success". 26.3은 방어구·보조손 저장 구조가 바뀌므로 ①③을 특히 확인.
- [ ] **MS-93 require_group_spawned·allow_empty 기본값** 🟢
  - 준비: `fixtures/missions/test/ms093_allow_empty.json`(6단계, 모두 time_limit_ticks 100 + time_limit_result success + success_grace_ticks 0). 단계가 시작될 때마다 채팅 "MS-93 <단계 id>"가 나온다.
  - 절차: start 후 아무것도 하지 않고 채팅 간격을 잰다.
  - 기대: A_never→B 5초(스폰된 적 없는 그룹은 require_group_spawned 기본 true라 거짓, MissionConditionRegistry.java:76-77). B_empty_ok→C 즉시(require false + allow_empty true). C_src_default→D 즉시(그룹은 스폰됐지만 생성원이 없어 빈 집합이고 spawn_sources_completed의 allow_empty 기본값은 true, 139행). D_src_strict→E 5초(allow_empty false). E_src_never→F 5초(그룹 미스폰). F_src_never_loose→종료 즉시. 즉 all_tracked_entities_dead의 allow_empty 기본값(false, 79행)과 spawn_sources_completed의 기본값(true, 139행)이 다르다. "즉시" 단계는 같은 틱에 이벤트 실행과 조건 판정이 이어져 메시지가 연달아 나온다(MissionManager.java:378-441). C·D 단계의 갑옷 거치대는 미션 종료 때 제거된다.
- [ ] **MS-94 player_vehicle_health_below** 🟡
  - 준비: `fixtures/missions/test/ms094_vehicle_health.json`(앵커 동쪽 4블록에 기체 생성).
  - 절차: start → ① 타지 않은 채 `/data merge entity @e[type=pomkotsmechs:pmvc01,limit=1,sort=nearest] {Health:1.0f}` → 5초 관찰. ② 그 기체에 탑승. ③ 대조: 다시 start하고 체력을 그대로 둔 채 탑승.
  - 기대: ① 탑승하지 않았으면 체력과 상관없이 거짓(플레이어의 탑승물이 PomkotsVehicleBase가 아니면 false, MissionConditionRegistry.java:124-131). ② 탑승하는 즉시 체력/최대 ≤ 0.5라 "MS-94 result=success"(target 기본 owner, mode 기본 any, 111-122행). ③ 최대 체력이면 진행하지 않는다(stop으로 종료). 종료 정리로 기체가 제거되며 탑승 중이면 내려진다.
- [ ] **MS-95 player_reached의 aabb와 radius** 🟢
  - 준비: `fixtures/missions/test/ms095_reached_aabb.json`.
  - 절차: start → ① 앵커 남쪽(+z) 10블록 지점의 x 방향 3블록 옆에 섰다가 중심으로 들어간다. ② 동쪽 10블록 지점에 같은 방식으로 들어간다. ③ 북쪽 10블록 지점에서 중심보다 x·z 모두 +2.5 떨어진 대각선 위치로 들어간다.
  - 기대: ① aabb의 min/max는 위치 기준 상대 좌표(x -2~2, y 0~3, z -1~1)이고 플레이어 발 위치가 그 안에 들어가야 성공(MissionConditionRegistry.java:217-230). x 3블록 옆에서는 대기. ② min/max가 뒤바뀌어도 AABB 생성자가 정규화하므로 ①과 같은 크기로 동작. ③ radius 3은 구가 아니라 ±3 정육면체라(231-233행) 거리 약 3.5인 대각선 위치에서도 성공. 단계마다 청록 영역 마커와 HUD "DESTINATION".
- [ ] **MS-96 콜백 자리표시자·선행 "/"·미션 presentation·거부된 시작·중단·덮어쓰기** 🟡
  - 준비: `fixtures/missions/test/ms096_callbacks.json`.
  - 절차: ① start → 5초 대기. ② 다시 start하고, 진행 중에 같은 start를 한 번 더 실행. ③ 남은 인스턴스를 `/pomkots:mission stop @s`. ④ `/pomkots:mission start @s pomkotsmechs:test/ms096_callbacks "say OVERRIDE ${result}" "say OVERRIDE-NG ${result}"` 후 5초 대기.
  - 기대: ① 중앙 연출 "MS-96 COMPLETE"/"mission-level on_success"(80틱). 지정한 style "mission_success"는 전달만 되고 화면 차이가 없다(기준선 메모). 채팅 두 줄 "[<이름>] MS-96 success owner=<이름> uuid=<플레이어 UUID>", "[<이름>] MS-96 id=pomkotsmechs:test/ms096_callbacks inst=[<인스턴스 UUID>] result=success"(선행 "/"는 제거, MissionManager.java:673-680). ② 두 번째 start는 "Mission start failed: The same mission is already running"(allow_concurrent_instances 기본 false, 615-619행). 이때도 실패 콜백이 인스턴스 없이 실행되어 "MS-96 failure inst=[] result=failure"(74-80, 677행). ③ "MS-96 FAILED" 연출(ABORTED에도 on_failure 사용, 217-218행)과 "MS-96 failure inst=[<UUID>] result=aborted". ④ 정의의 on_success.commands 대신 "[<이름>] OVERRIDE success" 한 줄만 나온다(69-72행).
- [ ] **MS-97 participant_disconnect fail·remove·ignore** 🟡
  - 준비: 전용 서버, A(소유자)와 B. `/team add ms`, `/team join ms A B`. `fixtures/missions/test/ms097_participant_fail.json`, `ms097_participant_remove.json`, `ms097_participant_ignore.json`.
  - 절차: 파일마다 A가 start → `/pomkots:mission list`로 uuid 확인 → B 접속 종료 → `/pomkots:mission debug <uuid>` → 10초 뒤 B 재접속 → 다시 debug → `/pomkots:mission stop A`.
  - 기대: fail: B가 나가는 즉시 실패 "MS-97-fail result=failure"(MissionManager.java:186-187). remove: 미션은 계속되고 debug의 participants에서 B가 빠진다(189-192행). 재접속해도 참가자로 돌아오지 않아 B에게 HUD가 다시 나타나지 않는다. ignore: 미션은 계속되고 B는 participants에 남는다. B 재접속 뒤 HUD가 다시 보이는지는 1.20.1에서 먼저 실측해 기록(onPlayerJoin은 마커만 동기화, 167-172행). stop 후 "result=aborted".

## 미션 DSL: 위치 지정

- [ ] **MS-98 anchor_facing(Mission Anchor 블록 방향)** 🟡
  - 준비: `fixtures/missions/test/ms098_anchor_facing.json`, `ms098b_anchor_facing_spawn.json`. 평지에서 `/setblock ~2 ~ ~ pomkotsmechs:mission_anchor[facing=east]`.
  - 절차: ① `/pomkots:mission start_at @s pomkotsmechs:test/ms098_anchor_facing ~2 ~ ~` → 배치 확인 후 "fwd" 마커로 이동. ② 블록을 `[facing=north]`로 다시 놓고 ①을 반복. ③ 일반 `/pomkots:mission start @s pomkotsmechs:test/ms098_anchor_facing`(앵커가 발밑 공기 블록). ④ `/pomkots:mission start @s pomkotsmechs:test/ms098b_anchor_facing_spawn`.
  - 기대: 기준점은 앵커 블록 바닥 중심이고 오프셋은 right/up/forward다(mission/event/MissionPositionResolver.java:45-61). ① facing=east면 전방 +x, 오른쪽 +z. "fwd" 위치 마커(display_height 3)가 블록 동쪽 8칸, 빨강 "right" 마커(hostile)가 남쪽 5칸·위 2칸, 5틱에 발광 갑옷 거치대가 동쪽 4칸·북쪽 2칸. 동쪽 8칸 반경 2 안에 들어가면 성공. ② facing=north면 전방 -z, 오른쪽 +x로 배치 전체가 돌아간다. ③ 첫 이벤트에서 채팅 "The Mission Anchor block has no horizontal facing. The mission will end." 후 실패(position_marker는 해석 오류를 채팅 안내로 바꾼다, mission/event/MissionEventRegistry.java:1029-1034). ④ 원인은 같지만 spawn_entities는 오류를 감싸지 않아 채팅 없이 조용한 실패(MissionEventRegistry.java:424-427, 기준선 메모).
- [ ] **MS-99 owner_facing과 owner 오프셋** 🟢
  - 준비: `fixtures/missions/test/ms099_owner_facing.json`.
  - 절차: ① `/tp @s ~ ~ ~ 180 30`(북쪽, 아래로 30도) → start → 배치 확인 → stop. ② `/tp @s ~ ~ ~ -90 0`(동쪽) → 다시 start.
  - 기대: yaw만 쓰고 pitch는 무시한다(MissionPositionResolver.java:67-76). ① 전방=북쪽(-z) 5칸에 발광 거치대, 오른쪽=동쪽(+x) 3칸·위 1칸에 작은 NoGravity 거치대. owner 타입 위치 마커는 이벤트 시점 소유자 위치의 4칸 위(이후 따라오지 않음, 62-66행). pitch 30이어도 높이 변화 없음. ② 전방=동쪽, 오른쪽=남쪽으로 바뀐다.
- [ ] **MS-100 tracked_entity·tracked_entity_facing** 🟢
  - 준비: `fixtures/missions/test/ms100_tracked_entity.json`.
  - 절차: start → 10초 관찰 → 2단계 시작 직후 채팅 확인.
  - 기대: "lead" 발광 거치대가 앵커 남쪽 6칸에 yaw 90(서쪽을 봄)으로 생긴다. 5틱 뒤 "follower"(작은 거치대)는 lead 기준 전방(서쪽) 4칸·오른쪽(북쪽) 2칸, 즉 lead에서 x-4, z-2(MissionPositionResolver.java:82-91). 위치 마커는 lead 위 3칸(77-81행). 2단계: preserve_tracked_groups가 없어 단계 전환 때 추적 그룹이 비워지므로(mission/runtime/MissionInstance.java:205) 채팅 "Tracked entity group could not be resolved: lead" 후 실패 콜백(MissionPositionResolver.java:191-192). 거치대는 종료 정리로 제거.
- [ ] **MS-101 absolute 위치(the_nether)와 차원이 섞인 loaded_areas** 🟡
  - 준비: 오버월드에서 시작. `fixtures/missions/test/ms101_absolute_nether.json`, `ms101b_cross_dimension.json`. 시작 전 `/forceload remove all`.
  - 절차: ① start → 네더 천장 위(0.5, 128, 0.5)로 옮겨진 뒤 `/forceload query`와 `/execute in minecraft:overworld run forceload query` → 10초 대기 → 오버월드 복귀 후 다시 두 query. ② `/pomkots:mission start @s pomkotsmechs:test/ms101b_cross_dimension`.
  - 기대: ① loaded_areas 두 개(앵커 주변, 네더 (0,0) 주변)가 각 차원에서 강제 로드된다(mission/support/MissionChunkManager.java:32-80). 플레이어가 네더 좌표로 이동하고 5틱에 NoAI 돼지가 (3.5, 128, 0.5)에 생긴다. 도착 + 10초 뒤 2단계에서 앵커로 차원 간 복귀, 종료 후 두 차원 모두 강제 로드 해제. ② from과 to의 차원이 달라 "Mission start failed: Loaded area crosses dimensions"와 실패 콜백 "MS-101b result=failure"(MissionManager.java:100-106).
- [ ] **MS-102 mission_anchor 위치의 다중 일치** 🔴
  - 준비: `fixtures/missions/test/ms102_mission_anchor_multi.json`. 앵커 주변 24블록 안에 Mission Anchor 블록 3개를 놓고 같은 ID를 준다: `/setblock ~6 ~ ~ pomkotsmechs:mission_anchor` → `/data merge block ~6 ~ ~ {pomkotsmechsMissionAnchorId:"spawnpt"}`. `~-6 ~ ~`, `~ ~ ~10`에도 같은 방식(MS-10과 같음).
  - 절차: start → 10초 관찰 → 2단계 시작 직후 채팅 확인.
  - 기대: spawn_entities와 position_marker는 일치하는 앵커마다 하나씩 배치한다(차원·좌표 순으로 정렬, MissionPositionResolver.java:103-113, 157-168). 각 앵커 위 1칸에 발광 거치대, 2칸에 위치 마커, 모두 3세트. 2단계 teleport_players는 단일 위치가 필요하므로 채팅 "Multiple Mission Anchors named 'spawnpt' exist within loaded_areas. Anchor IDs must be unique in the area." 후 실패(115-124행). 26.3에서는 BE NBT로 넣은 ID가 실제로 읽히는지가 핵심.

## 미션 DSL: 로딩 영역·정리·유예

- [ ] **MS-103 dynamic_loaded_area(follow_group·radius_chunks·forward_chunks)** 🟡
  - 준비: `fixtures/missions/test/ms103_dynamic_area.json`, `ms103b_dynamic_radius16.json`. 시작 전 `/forceload remove all`.
  - 절차: ① start → 1초 뒤 `/forceload query` → `/tp @e[tag=ms103_escort] ~160 ~ ~ 90 0` → 1초 뒤 `/forceload query` → `/kill @e[tag=ms103_escort]` → `/forceload query` → `/pomkots:mission stop @s` → `/forceload query`. ② `/pomkots:mission start @s pomkotsmechs:test/ms103b_dynamic_radius16`.
  - 기대: ① 호위 돼지(NoAI, yaw 90) 기준 radius_chunks 2 → 5x5=25청크, forward_chunks 3 → 진행 방향으로 폭 5·길이 3 띠 15청크, 합계 40청크(MissionChunkManager.java:221-268). 정지 상태라 진행 방향은 속도 대신 yaw를 따르므로 띠는 서쪽으로 붙는다. 이동 후에도 40청크가 새 위치를 따라가고 이전 위치는 해제된다(123-153행). 돼지가 죽으면 갱신을 멈춰 마지막 40청크가 남는다(97-98행, 기준선 메모). stop 후 0청크. ② (2x16+1)²=1089청크가 인스턴스 한도(기본 1024)를 넘어 첫 갱신에서 실패 "MS-103b result=failure". 채팅 사유는 없고 서버 로그 "Finished mission … with FAILURE: Mission dynamic force chunk limit exceeded: 1089"(MissionChunkManager.java:119-121, MissionManager.java:347-351).
- [ ] **MS-104 cleanup_tracked_entities와 preserve_tracked_groups** 🟢
  - 준비: `fixtures/missions/test/ms104_cleanup_preserve.json`.
  - 절차: start → 5초 대기 → `/execute if entity @e[tag=ms104_keep]`, `/execute if entity @e[tag=ms104_drop]` → 2단계에서 돼지 처치 → 3단계 10초 동안 `/execute if entity @e[tag=ms104_left]` → 종료 후 다시 확인.
  - 기대: 1단계 끝에 cleanup true로 정리하되 keep_me는 건너뛰므로 돼지는 남고 소는 사라진다(MissionManager.java:860-868). 2단계 HUD "TARGETS 1"(보존된 그룹), 돼지 처치 즉시 진행(grace 0). 양(leftover)은 2단계 cleanup 기본값 false라 남지만 추적 그룹에서는 빠진다(MissionInstance.java:205-206). 3단계 all_tracked_entities_dead "leftover"는 스폰 기록이 지워져 거짓 → 10초 뒤 시간 성공. 미션 종료 정리에서 양도 제거(정리 목록은 단계가 바뀌어도 유지, MissionManager.java:227).
- [ ] **MS-105 success_grace_ticks와 유예 중 판정** 🟡
  - 준비: `fixtures/missions/test/ms105_success_grace.json`(성공 elapsed 40틱, success_grace_ticks 200, 실패 any_of[elapsed 60, 막대기 소지], 100틱 이벤트, 단계 presentation).
  - 절차: ① start 후 아무것도 하지 않고 15초 관찰. ② 다시 start → 채팅 "MS-105 grace begins now"가 보인 뒤 10초 안에 `/give @s minecraft:stick`.
  - 기대: ① 40틱에 성공이 확정되고 200틱 유예가 시작된다. 유예 중에는 이벤트가 실행되지 않아 100틱의 "…(must not appear)"가 끝내 나오지 않고(MissionManager.java:355-376), 실패 조건 안의 elapsed 60도 무시된다(512-530행). 240틱에 "MS-105 STAGE CLEAR" 연출 → "MS-105 stage end" → "MS-105 result=success". ② 유예 중에도 시간 외 실패 조건은 판정되므로 막대기를 받는 즉시 "MS-105 STAGE FAILED" 연출과 "result=failure"(357-362행).

## 미션 DSL: 스폰 옵션

- [ ] **MS-106 spread·radial_spread·snap_to_surface·entities·persistent·show_marker** 🟡
  - 준비: `fixtures/missions/test/ms106_spawn_spread.json`.
  - 절차: start → 배치 관찰(F3 좌표) → `/data get entity @e[tag=ms106_persist,limit=1] PersistenceRequired`와 `@e[tag=ms106_plain,limit=1]` 비교 → stop.
  - 기대: "spread": 발광(glowing) 거치대가 앵커 남쪽 8칸을 중심으로 x ±5, z ±1(크기의 절반씩) 안에 8개(MissionEventRegistry.java:1172-1182). "ring": radial_spread(min_radius 6, max_radius 7)가 있으면 spread x/z(50)는 무시되고 앵커 반경 6~7 고리 위에 8개. show_marker false라 `pomkots_mission_hide_marker` 태그가 붙어 이 8개에는 마커가 없다(455-457행, mission/support/MissionTargetMarkerService.java:50-53). "float": snap 없는 3개는 앵커 위 10칸에 떠 있고, snap_to_surface 3개는 지표면(MOTION_BLOCKING_NO_LEAVES)으로 내려와 있다(943-949행). "mixed": entities 목록에서 개체마다 무작위로 골라 소·양이 섞인 6마리(431행, 시드는 인스턴스 UUID와 단계 틱). "persist": persistent true 허스크만 PersistenceRequired 1b(484행).
- [ ] **MS-107 placement: connected_air_space·outdoor_air_space·attempts·required_space·fallback** 🟡
  - 준비: `fixtures/missions/test/ms107_spawn_placement.json`. 시작 위치에서 유리 벽 `/fill ~3 ~ ~-6 ~3 ~3 ~6 minecraft:glass`, 돌 지붕 `/fill ~-8 ~4 ~-8 ~-2 ~4 ~8 minecraft:stone`을 만든다(지붕 아래는 비워 둔다).
  - 절차: 같은 위치에서 start → 20초 관찰.
  - 기대: 후보는 spread로 뽑고 loaded_areas 밖은 건너뛴다(MissionEventRegistry.java:905-910). "conn"(0틱): 후보 높이에서 앵커+1.5로 그은 충돌 광선이 막히면 탈락하므로(912-918행) 발광 거치대 10개가 모두 유리 벽 서쪽(앵커 쪽)에 놓인다. "outdoor"(20틱): 후보 위 2칸에서 하늘이 보여야 하므로(920-924행) 작은 거치대 10개가 돌 지붕 아래에는 놓이지 않는다. "fallback"(40틱): required_space 40x4x40 상자가 벽·지붕과 겹쳐 3번 모두 실패하고 fallback origin이라 2개가 앵커 정위치에 겹쳐 생긴다(926-933행). 2단계 "nospace": 64x2x64가 유리 벽과 겹쳐 attempts 5번 모두 실패하고 fallback event_failure(기본값)라 채팅 "No outdoor air space was found after 5 attempts. The mission will end." 후 실패(937-940행).
- [ ] **MS-108 health_modifier·attack_modifier·attack_objective·enable_raid_behavior** 🟡
  - 준비: `fixtures/missions/test/ms108_modifiers_objective.json`. 비교용으로 `/summon pomkotsmechs:pms01 ~ ~ ~-20 {NoAI:1b,Tags:["ms108_ref"]}`.
  - 절차: start → 2초 뒤 `/data get entity @e[tag=ms108_a,limit=1] Health`, `ms108_b`, `ms108_c`, `ms108_ref` 비교, `/data get entity @e[tag=ms108_a,limit=1] pomkotsmechsMonsterHealthModifier` → 30초 관찰(서바이벌로 A를 한 번 때려 본다) → 2단계 채팅 확인.
  - 기대: A(pms01)는 첫 틱에 최대 체력이 기본값의 2배(entity/monster/GenericPomkotsMonster.java:307-322), 공격력 0.5배(437행). 무적 돼지(vip)를 방어 대상으로 삼아 공격한다(MissionEventRegistry.java:498-507). B는 enable_raid_behavior가 없지만 BaseSmallMonsterEntity라 attack_objective만으로 같은 레이드 동작을 한다(494-497행). C(허스크)는 GenericPomkotsMonster가 아니라 health_modifier가 무시되어 체력 20, 대상만 돼지로 지정된다(463-465, 493행). 플레이어가 A를 때리면 A가 공격자를 노리는지 확인(entity/monster/mob/goal/RaidTargetGoal.java:87-95). 2단계: `group:nobody`는 해석되지 않아 IllegalArgumentException "attack_objective could not be resolved: group:nobody", 채팅 없이 조용한 실패(490-492행).
- [ ] **MS-109 spawn_source(Pmc02 포드)와 child 배율·spawn_sources_completed** 🔴
  - 준비: `fixtures/missions/test/ms109_spawn_source_pmc02.json`(pmc02에 `pomkotsmechsSpawnTargetMobs` [pmss01, pmss02, pmss03, minecraft:zombie]). 비교용 `/summon pomkotsmechs:pmss01 ~ ~ ~-20 {NoAI:1b,Tags:["ms109_ref"]}`.
  - 절차: start → 포드가 열릴 때까지 관찰 → 나온 개체의 Health를 ms109_ref와 비교 → 모두 처치.
  - 기대: 앵커 남쪽 10칸에 pmc02(7x7)가 생기고, 지상에 있으므로 약 30틱 뒤 "open" 애니메이션과 함께 pmss01·pmss02·pmss03이 ±4, 위 5칸에 나온다. minecraft:zombie는 모드 엔티티가 아니라 조용히 건너뛴다(entity/monster/carrier/Pmc02Entity.java:96-128, util/Utils.java:591-600). 자식은 child_health_modifier 0.5(최대 체력 절반)·child_attack_modifier 2.0을 받고, 포드의 대상(owner)을 물려받으며 objective_group "pod_kids"로 추적된다(mission/support/MissionSpawnTrackingService.java:39-59). 포드는 남은 목록이 비면 완료(hasPendingMissionSpawns false)되고 약 80틱 뒤 스스로 사라진다. 세 마리 처치 후 20틱 유예 뒤 "MS-109 result=success".
- [ ] **MS-110 수송기 Pmc01: flight_target·drop_trigger·xz_distance** 🔴
  - 준비: `fixtures/missions/test/ms110_carrier_pmc01.json`(loaded_areas 앵커 ±80, pmc01 위치 앵커 (-60, 30, 0), `pomkotsmechsContainerType:"pomkotsmechs:pmc02"`, 자식 pmss01 2개). 물이 없는 평지.
  - 절차: start → 앵커에 서서 수송기를 관찰 → 나온 2마리 처치.
  - 기대: 수송기(3x15)가 곧바로 pmc02 컨테이너를 만들어 10칸 아래에 매단다. 컨테이너는 수송기의 배율·레이드 상태를 받아 source_group "carriers"에 추가된다(Pmc01Entity.java:105-202, MissionSpawnTrackingService.java:50-54). 수송기는 flight_target(앵커 동쪽 60칸) 쪽으로 날다가, drop_trigger(앵커)와의 xz 거리가 6 미만이고 아래 첫 블록이 물이 아니면 컨테이너를 떨어뜨린다(MissionEventRegistry.java:1184-1217). 그 뒤 60틱 후 사라진다. 컨테이너는 착지 약 30틱 뒤 pmss01 2마리를 내놓는다(drop_kids). 수송기는 컨테이너를 만든 직후 완료로 간주되고(Pmc01Entity.java:374-376) 컨테이너는 내용물을 내놓은 뒤 완료되어 spawn_sources_completed가 참이 된다. 2마리 처치 후 "MS-110 result=success". 600틱 수명 안에 투하 지점에 닿지 못하면 수송기가 스스로 사라져 시간 제한 실패가 된다(1.20.1에서 비행 속도를 실측해 기록).
- [ ] **MS-111 boss_state(inactive_pose·activated)·max_health·suppress_health_stage_drops·suppress_death_drops** 🔴
  - 준비: `fixtures/missions/test/ms111_boss_state.json`. 서바이벌로 드롭을 줍지 않도록 크리에이티브 유지.
  - 절차: start → ① 1단계 30초 동안 두 보스 자세 비교, `/data get entity @e[type=pomkotsmechs:pmb03,limit=1,sort=nearest] pomkotsmechsBossInactiveStanding`. ② 2단계(1단계 보스는 cleanup으로 제거) `/damage @e[tag=ms111_on,limit=1] 12 minecraft:generic_kill` → `/damage @e[tag=ms111_on,limit=1] 30 minecraft:generic_kill`(다운 모션이 끝난 뒤) → `/damage @e[tag=ms111_on,limit=1] 200 minecraft:generic_kill`. ms111_off에도 같은 순서. ③ 검으로 비활성 보스를 때려 본다.
  - 기대: ① 둘 다 비활성(AI_MODE_INACTIVE, 공격 안 함, entity/monster/boss/BaseBossEntity.java:660-684). "down"은 쓰러진 자세, "standing"은 선 자세(MissionEventRegistry.java:857-874). ② 최대 체력 120(473-480행). 12 피해(120→108, 비율 0.9 → 단계 4): 단계 4로 내려갈 때는 반응하지 않는다. 30 피해(→78, 단계 3): 다운 모션(onSmallDown)과 함께 ms111_on만 파츠·블루프린트를 흩뿌린다(BaseBossEntity.java:311-332). 다운 중의 피해는 단계 판정을 건너뛴다(316행). 200 피해로 사망하면 ms111_on만 사망 드롭이 있고 ms111_off는 없다(mixin/LivingEntityMixin.java:48). ③ 피해 없음: hurt는 genericKill만 받고, 추가 히트박스 경로도 비활성이면 거부한다(275-288행). 26.3은 hurt 시그니처가 바뀌므로 `/damage` 경로를 특히 확인.
- [ ] **MS-112 activate_entities: selector.group·instant·initial_hate / boot·restore·preserve_health_on_restore** 🔴
  - 준비: `fixtures/missions/test/ms112_activate_instant.json`, `ms112b_activate_restore.json`. 보스가 공격하는지 보려면 서바이벌. ms112b용으로 시작 위치에서 `/summon pomkotsmechs:pmb03 ~ ~ ~15 {pomkotsmechsBossActivated:0b,pomkotsmechsBossInactiveStanding:1b,Rotation:[180f,0f]}`을 놓고 좌표를 적어 둔다.
  - 절차: ① ms112 start → 3초 뒤 2단계에서 보스 반응 관찰 → 20초 후 종료. ② ms112b start → 부팅 관찰 → `/damage @e[type=pomkotsmechs:pmb03,limit=1,sort=nearest] 50 minecraft:generic_kill` → `/tp @e[type=pomkotsmechs:pmb03,limit=1,sort=nearest] ~10 ~ ~` → `/data get entity @e[type=pomkotsmechs:pmb03,limit=1,sort=nearest] Health` → `/give @s minecraft:stick` → 다시 Health와 위치 확인.
  - 기대: ① selector{base_class "pomkotsmechs:base_boss", ai_mode "inactive", group "sleeper"}로 살아 있는 비활성 보스를 찾아(MissionEventRegistry.java:789-799) instant로 바로 기동한다(SE_SCAN1, AI 전투 단계, BaseBossEntity.java:252-264). initial_hate 200이 소유자에게 들어가 소유자를 노린다. 이 보스는 같은 미션이 스폰해 이미 정리 정책(discard)이 있으므로 복원 대상이 되지 않고 종료 때 제거된다(MissionEventRegistry.java:838-841). "Activated!!" 타이틀과 보스 음악 여부는 1.20.1에서 먼저 실측해 기록(타이틀은 INACTIVE→다른 모드 전환을 updateAiMode가 볼 때만 보내는데, instant·boot 모두 AI 모드를 직접 바꾼다, 226-228, 252-258, 689-710행). ② selector.position(앵커)+radius 40에서 가장 가까운 비활성 보스를 boot로 기동(약 98틱 부팅 후 활동). 막대기를 받는 순간 실패하고 restore가 실행되어 보스가 기록된 위치·방향으로 돌아가고 헤이트가 지워지며 비활성으로 돌아간다(MissionManager.java:916-938). preserve_health_on_restore false지만 체력은 깎인 값 그대로다(기준선 메모). 미션 태그(`pomkots_mission:…`)는 제거된다.
- [ ] **MS-113 spawn_piloted_mech 세부: weapons·texture_color·supply_consumables·additional_circuits·action_range·objective_entity** 🔴
  - 준비: `fixtures/missions/test/ms113_piloted_mech_options.json`(guardian, license intermediate, action_range 12, objective_entity mech).
  - 절차: start → `/data get entity @e[type=pomkotsmechs:pmvc01,limit=1,sort=nearest] Items`, `… pomkotsmechsTextureColor` → 기체를 공격해 시작 위치에서 20칸 넘게 끌어낸 뒤 멀리 물러나 전투를 끊고 관찰 → 기체를 파손시킨다.
  - 기대: Items의 Slot 0~5 rusty 파츠·shiga·narita, 6 shakuji, 7 tenpou, 8 kawasemi(right_shoulder), 9 kutara(left_shoulder)(mission/event/MissionPilotedMechSpawner.java:100-108). supply_consumables 기본 true라 12번에 magazinerifle 32(shakuji는 RIFLE), 13번은 비어 있음(tenpou는 MELEE), 14번 magazinemissile 12(kawasemi), 15번 magazinerifle 32(kutara), 16번 pellet 64, 에너지 충전(113-139행). 63번에 offence rare 회로(스킬 rifle_attack_up_2, target_assist_soft). texture_color 3 = red 도색(client/model/parts/BasePartsItemModel.java:13). 전투가 아닐 때 기체가 시작 위치 반경 12 밖에 있으면 돌아가려 한다(MissionPilotedMechSpawner.java:60, entity/npc/pilot/ai/MechAutoController.java:265, 377-390). objective_entity mech라 추적 대상은 기체이고, 기체 파손(isBroken)도 사망으로 본다(MissionConditionRegistry.java:191-202). 파손 후 "MS-113 result=success". 기체·파일럿은 저장되지 않는다(setShouldSave(false), MissionPilotedMechSpawner.java:53, 100).
- [ ] **MS-114 wingman master=nearest_participant와 master 오용** 🟡
  - 준비: 멀티 2인(A 소유자, B), `/team add ms`, `/team join ms A B`. `fixtures/missions/test/ms114_wingman_nearest.json`. B가 앵커 북쪽 6칸 근처, A는 20칸 이상 떨어진 곳에 선다.
  - 절차: A가 `/pomkots:mission start A pomkotsmechs:test/ms114_wingman_nearest` → B가 이리저리 이동 → 60초 후 2단계 결과 확인.
  - 기대: 생성 위치에서 가장 가까운 참가자 B가 master가 되어 윙맨 기체가 B를 따라간다(MissionEventRegistry.java:699-703). 2단계: role guardian에 master를 주면 IllegalArgumentException "pilot.master is only valid for role=wingman", 채팅 없이 조용한 실패. 대조: 참가자가 모두 다른 차원에 있으면 "Wingman master 'nearest_participant' could not be resolved. The mission will end."(예상된 실패).

## 미션 DSL: 이벤트 세부 옵션

- [ ] **MS-115 spawn_transport_ship 경로 키와 정지 판정** 🔴
  - 준비: `fixtures/missions/test/ms115_transport_route.json`. 시작 위치 기준으로 물길을 만든다: `/fill ~-8 ~ ~12 ~48 ~8 ~68 minecraft:air` → `/fill ~-8 ~-2 ~12 ~48 ~-1 ~68 minecraft:water`. 두 번째 회차용 막힘: `/fill ~20 ~-2 ~12 ~22 ~6 ~28 minecraft:glass`.
  - 절차: ① 막힘 없이 start → 수송선을 따라가며 관찰. ② 유리 벽을 세운 뒤 start.
  - 기대: ① 수송선(12x6)이 앵커 남쪽 20칸 수면에 생기고, show_marker false라 마커가 없다(MissionEventRegistry.java:205). 20틱에 move_to "end": 첫 목표는 route[0] "start"(entity/event/TransportShipEntity.java:108-114). speed 0.35, turn_speed_degrees 4(°/틱), arrival_radius 6, water_surface_offset 0.5(수면보다 0.5 위), water_search_range 6(기준 높이 위아래 6칸에서 수면 탐색)으로 이동(155-224행). "mid"→"end" 도착 후 WAITING이 되어 성공. 이동 중 movement_controller는 이동 애니메이션을 반복한다(382-392행). ② 벽에 막혀 stuckTicks가 stuck_limit_ticks 60에 닿으면 STUCK 상태가 되고, 조건 ticks(400)와 관계없이 transport_ship_stuck이 바로 참이 되어 약 3초 뒤 실패(TransportShipEntity.java:132-134, 203-206). 별도로 `/kill`로 파괴하면 action_controller의 "destroy" 애니메이션(357행).
- [ ] **MS-116 마커 태그(hostile·hide)와 nbt Tags** 🔴
  - 준비: `fixtures/missions/test/ms116_marker_tags.json`.
  - 절차: start → 네 방향을 둘러보고 화면 밖으로 돌려 가장자리 화살표도 본다.
  - 기대: nbt로 붙인 태그가 그대로 쓰인다. 동쪽 돼지(`pomkots_mission_hostile_marker`)는 빨강 마커, 남쪽 돼지는 녹색, 서쪽 허스크(`pomkots_mission_hide_marker`)는 마커 없음, 북쪽 허스크는 Enemy라 빨강(MissionTargetMarkerService.java:50-57).
- [ ] **MS-117 drop_item pickup_delay** 🟡
  - 준비: `fixtures/missions/test/ms117_drop_item_delay.json`. 앵커 위에 그대로 선다.
  - 절차: start 후 움직이지 않는다.
  - 기대: 발밑에 다이아몬드 2개가 떨어지고 화살표 패널(그룹 `__marker_item_loot`) 표시(MissionEventRegistry.java:1010-1016). pickup_delay 100이라 약 5초 동안 주워지지 않다가 그 뒤 자동으로 주워진다(1001행). HUD "ITEM  PENDING"→"ITEM  ACQUIRED", "MS-117 result=success".
- [ ] **MS-118 mission_effect의 effect_radius·frequency·period_ticks·edge_fade_ticks** 🔴
  - 준비: `fixtures/missions/test/ms118_mission_effect.json`. 멀티 3인이면 좋고, 1인이면 위치를 바꿔 세 번 실행한다.
  - 절차: 앵커(0칸), 앵커에서 10칸, 25칸 떨어진 곳에서 각각 시작 직후 대기(효과는 100틱에).
  - 기대: 25칸(반경 20 밖)에서는 소리·흔들림·오버레이가 모두 없다(MissionEventRegistry.java:315-318). 0칸은 intensity 6, 10칸은 6×(1-10/20)=3으로 흔들림이 약하다(319-323행). frequency 4라 기본(1)보다 빠르게 떨린다. se_alert가 hostile 카테고리·볼륨 2·피치 0.8로 들린다(옵션의 적대적 생물 음량을 0으로 하면 안 들리는지 확인). 오버레이는 하늘색(#00A0FF) 최대 알파 0.5, 160틱 동안 40틱 주기로 깜빡이고 처음과 끝 20틱은 서서히 나타나고 사라진다.
- [ ] **MS-119 command 이벤트의 source·permission·suppress_output** 🟡
  - 준비: `fixtures/missions/test/ms119_command_options.json`.
  - 절차: start 후 7초 동안 채팅과 주변 블록 확인.
  - 기대: 20틱: 소유자 소스·출력 표시라 소유자 머리 위 3칸에 금 블록과 "Changed the block at …"(MissionEventRegistry.java:1060-1076). 40틱: 출력 억제(기본)라 메시지 없이 4칸 위 다이아몬드 블록. 60틱: permission 0인 소유자 소스로는 `say`(권한 2)를 쓸 수 없어 실행되지 않고, 출력 표시라 소유자에게 빨간 명령 오류가 보인다(억제했다면 오류도 안 보인다). 80틱: 서버 소스는 앵커 위치·차원에서 실행되어 앵커 남쪽 2칸에 에메랄드 블록, 선행 "/"는 제거. 서버 소스의 결과 메시지가 OP에게 어떻게 보이는지는 1.20.1에서 먼저 실측해 기록. 100틱: permission 2면 `say`가 실행되어 "[<이름>] MS-119 permission two".
- [ ] **MS-120 mission_presentation style과 radio interrupt·targets** 🔴
  - 준비: `fixtures/missions/test/ms120_presentation_radio.json`과 MS-126의 라디오 픽스처(`fixtures/radio/test/ms126_portraits.json`)를 함께 설치하고 reload.
  - 절차: start 후 15초 관찰.
  - 기대: 0틱 "MS-120 A"(style 생략 → 기본 "stage_start", MissionEventRegistry.java:1084)와 1틱 "MS-120 B"(style "anything")가 차례로 같은 모양으로 표시된다(style은 클라이언트에서 쓰이지 않음, 기준선 메모). 140틱 basic_welcome(targets owner)이 시작되고, 145틱 ms126_slim은 queue라 뒤에 대기, 150틱 ms126_entity_bust는 replace라 대기열과 현재 메시지를 지우고 바로 표시된다(client/hud/RadioCommunicationManager.java:27-35). 결과적으로 ms126_slim은 끝내 표시되지 않는다.
- [ ] **MS-121 cutscene 이벤트 target.type entity_group** 🔴
  - 준비: `fixtures/missions/test/ms121_cutscene_entity_group.json`(샘플 컷씬 `pomkotsmechs:samples/basic_orbit` 사용).
  - 절차: start → 1초 뒤 컷씬 관찰 → 2단계 채팅 확인.
  - 기대: 1단계: 그룹 "star"의 첫 살아 있는 개체(돼지)의 바운딩 박스 중심을 기준으로 궤도 컷씬이 재생되고, 대상 엔티티로 넘겨지므로 돼지를 죽이면 바로 끝난다(MissionEventRegistry.java:368-393). 2단계: 빈 그룹이라 IllegalArgumentException "Cutscene target group is empty: nobody", 채팅 없이 조용한 실패.

## 컷씬·라디오 세부 옵션

- [ ] **MS-122 orbit: start_fade false·clockwise·angular_speed_degrees** 🔴
  - 준비: `fixtures/cutscenes/test/ms122_orbit_nofade_cw.json`. 방향 표지: `/setblock ~-10 ~ ~ minecraft:gold_block`(대상), `/setblock ~-10 ~ ~8 minecraft:blue_wool`(대상 남쪽), `/setblock ~-10 ~ ~-8 minecraft:red_wool`(대상 북쪽).
  - 절차: 같은 자리에서 ① `/pomkots:cutscene play_pos @s pomkotsmechs:samples/basic_orbit ~-10 ~1 ~` ② `/pomkots:cutscene play_pos @s pomkotsmechs:test/ms122_orbit_nofade_cw ~-10 ~1 ~`.
  - 기대: 시작 각도는 시청자→대상 방향으로 정해져(cutscene/CutsceneCameraEntity.java:108) 두 경우 모두 카메라가 대상 동쪽(플레이어 쪽)에서 출발한다. ① clockwise false: 파랑(남쪽)을 먼저 지난다. 동→남→서 순서라 위에서 북쪽을 위로 놓고 보면 시계 방향(109, 188, 251-252행, 기준선 메모). ② start_fade false라 시작 페이드 없이 바로 전환(103행). clockwise true: 빨강(북쪽)을 먼저 지난다. 4°/틱 × 90틱 = 정확히 한 바퀴, 반경 8·높이 4.
- [ ] **MS-123 linear_sessions relative_to_target_yaw** 🔴
  - 준비: `fixtures/cutscenes/test/ms123_linear_relative.json`. `/summon minecraft:pig ~6 ~ ~ {NoAI:1b,Rotation:[90f,0f],Tags:["ms123"]}`(서쪽을 봄).
  - 절차: ① `/pomkots:cutscene play_entity @s pomkotsmechs:test/ms123_linear_relative @e[tag=ms123,limit=1]` ② `/pomkots:cutscene play_pos @s pomkotsmechs:test/ms123_linear_relative ~6 ~ ~`.
  - 기대: 세션 좌표는 대상 기준이고 relative_to_target_yaw는 대상 엔티티가 있을 때만 적용된다(CutsceneCameraEntity.java:104-105, 501-504). ① 로컬 +z가 돼지 정면(서쪽)이 되어 1세션은 돼지 서쪽 10칸→4칸으로 다가오며 계속 돼지를 본다(track). 2세션은 로컬 +x가 돼지의 왼쪽(남쪽)이라 남쪽 6칸→북쪽 6칸으로 지나가며 시작 때 방향으로 시선이 고정된다(fixed). ② 회전이 없어 1세션은 대상 남쪽(+z) 10칸→4칸, 2세션은 동쪽 6칸→서쪽 6칸. 세션 사이에 짧은 페이드.
- [ ] **MS-124 aerial_approach** 🔴
  - 준비: `fixtures/cutscenes/test/ms124_aerial.json`. `/summon minecraft:pig ~20 ~ ~ {NoAI:1b,Tags:["ms124"]}`.
  - 절차: `/pomkots:cutscene play_entity @s pomkotsmechs:test/ms124_aerial @e[tag=ms124,limit=1]`.
  - 기대: 시작 페이드 후 눈 위치에서 40틱 동안 30칸 상승하며 시선이 바로 아래(pitch 90)로 바뀐다(ascent_height, ascent_duration_ticks). 이어서 30틱 동안 돼지 쪽으로 돌고(turn_duration_ticks), 60틱 동안 돼지에서 수평 12칸 떨어진 상승 쪽 지점, 돼지 높이 +6까지 접근한다(approach_duration_ticks, approach_distance, target_height; cutscene/CutsceneDefinitionRegistry.java 27-164의 aerial 검증 범위 안). 총 130틱 뒤 종료 페이드.
- [ ] **MS-125 direct_approach·direct_approach_orbit** 🔴
  - 준비: `fixtures/cutscenes/test/ms125_direct.json`, `ms125_direct_orbit.json`. `/summon minecraft:pig ~15 ~ ~ {NoAI:1b,Tags:["ms125"]}`.
  - 절차: 각각 `/pomkots:cutscene play_entity @s <ID> @e[tag=ms125,limit=1]`.
  - 기대: direct: start_fade false라 바로 시작. 시선은 rotation_duration_ticks 20틱에 걸쳐 돼지로 돌고, 이동은 movement_delay_ticks 10틱 뒤 시작해 80틱까지 돼지에서 플레이어 쪽으로 5칸, 돼지 높이 +3인 지점까지 선형 이동한다. direct_orbit: 60틱 접근(approach_duration_ticks) 후 같은 지점에서 끊김 없이 반경 6(approach_distance), 3°/틱으로 80틱(orbit_duration_ticks) 동안 돈다. clockwise false라 MS-122 ①과 같은 방향.
- [ ] **MS-126 라디오 초상 player_model slim/wide·entity_model offset_x/offset_y/bust_up·texture** 🔴
  - 준비: `fixtures/radio/test/ms126_portraits.json`(메시지 7개, ID `pomkotsmechs:test/ms126_*`).
  - 절차: 차례로 `/pomkots:radio play @s pomkotsmechs:test/ms126_slim`, `…ms126_wide`, `…ms126_entity_plain`, `…ms126_entity_offset`, `…ms126_entity_bust`, `…ms126_texture_offset`, `…ms126_entity_nonliving`. 하나가 끝난 뒤 다음을 실행한다.
  - 기대: slim은 팔이 3px인 Alex 모델, wide는 4px Steve 모델. 둘 다 크기 36·max(0.1, scale), pitch는 머리에만, yaw는 몸 전체에 적용되고 다리는 숨겨진다. slim에 넣은 offset_x/offset_y/bust_up은 무시된다(client/hud/RadioCommunicationHud.java:147-196). entity_plain 대비 entity_offset은 오른쪽 16px·위 12px로 옮겨진다(renderX = x+32+offset_x, renderY = baseY+offset_y). entity_bust는 1.5배로 커지고 기준선이 36px 아래(y+64+36)로 내려가 64px 창 안에 상반신 위주로 보인다(198-239행, 창 125행). texture는 이미지만 그리며 yaw/pitch/scale/offset/bust_up이 모두 무시된다. minecart는 LivingEntity가 아니라 초상 칸이 비어 있다(214행). 텍스트는 각 100틱.

## 기타: 아레나·레이드·상인·터렛·레이더

- [ ] **MS-127 아레나 intro_02·intro_03·outro_01·outro_02와 camera_ 카메라 잔존** 🔴
  - 준비: MS-66·MS-68 완료. 감시 데이터팩 `fixtures/datapacks/pomkots_ms_watch`를 월드 `datapacks/`에 복사하고 `/reload`. 사이드바 "MS-127 watch"에 arena_camera·cutscene_camera·mission_marker 개수가 매 틱 표시된다.
  - 절차: ① MS-71 절차로 NPC 랭크 매치를 시작해 OPENING을 스톱워치로 잰다. ② 전투에서 이긴다(MS-71의 단축 명령 사용). ③ 다시 매치해 이번에는 상대에게 격파당할 때까지 반격하지 않는다. ④ 가능하면 MS-75처럼 플레이어 대 플레이어로 한 번 더 한다.
  - 기대: OPENING 시작 때 도전자(플레이어)에게만 카메라가 생겨 arena_camera 1(상대가 ServerPlayer가 아니면 건너뜀, misc/arena/util/ArenaUtil.java:276-312, 런타임 키 `camera_<플레이어 UUID>`). 1ms 이후 intro_01 함성 + "Rank N"/이름, 5초 intro_02 상대 기체명(20/80/20), 8초(elapsed+2000 ≥ 10000) intro_03 화면 페이드(20/20/15)와 "Get Ready?", 10초 "Fight!"와 함께 시점 복귀(misc/arena/core/state/OpeningProcessor.java:44-90, 167-173). 시점은 돌아오지만 restoreCamera는 엔티티를 지우지 않아(ArenaUtil.java:335-354) arena_camera가 전투 시작 후 약 5초 더 1로 남았다가 수명 300틱에 0이 된다(misc/arena/core/ArenaCameraEntity.java:19, 24). ② 승리: VICTORY에서는 패자가 승자를 보도록 카메라를 만드는데 패자가 NPC라 생성되지 않는다(misc/arena/core/state/VictoryCeremonyProcessor.java:18-22). 시점 변화 없음, arena_camera 0. 1초 outro_01 "Winner"(20/40/20), 5초 이후(elapsed+1000 > 6000) outro_02 페이드(20/30/20), 6초 RETURNING(VictoryCeremonyProcessor.java:15, 33-70). ③ 패배: 플레이어 시점이 승자(NPC 기체)를 비추는 카메라로 바뀌고 arena_camera 1, 6초 뒤 시점 복귀. ④ PvP: OPENING에서 arena_camera 2, VICTORY에서는 패자 쪽만 1. 무승부면 VICTORY 카메라 없음.
- [ ] **MS-128 레이드 spawn_random(spawn_mobs_in_closed_area·range·amount)** 🟡
  - 준비: 데이터팩 `fixtures/datapacks/pomkots_ms_raid`를 월드 `datapacks/`에 복사하고 `/reload`(raid.json은 키 단위로 병합). 평지, 시작 위치 5칸 안에 3칸 높이 돌기둥 몇 개를 세운다.
  - 절차: `/pomkots:raidstart ms128_spawn_random "say WIN" "say LOSE"` → 5초 관찰 → 나온 몹을 모두 처치(`/kill @e[type=pomkotsmechs:pms01]`, `/kill @e[type=pomkotsmechs:pmss01]`).
  - 기대: "Raid Started"와 함께 sweep 레이드 컨트롤러가 명령 실행 위치에 생긴다(PomkotsCommands.java:707-719). 20틱: 보스바 플레이어에게 "MS-128 r1 open area"(entity/event/RaidControllerEntity.java:586-602). pms01 4마리가 반경 0~6((range_x+range_z)/2) 안, 높이 0~8칸 위에 무작위로 생긴다. range_y 0은 쓰이지 않고 closed false는 검사가 없어 공중에서 떨어지거나 기둥 속에 낄 수 있다(673-714행). spawn_targets의 snbt(Glowing)는 적용되지 않는다(633-671행). 60틱: "MS-128 r2 closed area". minecraft:zombie는 모드 엔티티가 아니라 목록에서 빠져 pmss01만 4마리(Utils.java:591-600). 각 위치는 컨트롤러 높이 이상이고 컨트롤러까지 시선이 트이며 2x2x2가 빈 곳이고, 20번 안에 못 찾으면 컨트롤러 위치. 보스바 "Target Monsters: n/8"(542행). 모두 처치하면 "Mission Complete!!"와 WIN 명령. advancement 키가 없어 업적은 없다(757-762행).
- [ ] **MS-129 상인 풀 MATERIAL·CONSUMABLE과 잘못된 카테고리** 🟡
  - 준비: 데이터팩 `fixtures/datapacks/pomkots_ms_trader`를 월드 `datapacks/`에 복사(MATERIAL 10, CONSUMABLE 10, 소문자 "material" 1). 풀은 게임 실행당 한 번만 만들어지므로(MechTraderEntity.java:134-137) 게임을 완전히 재시작한다. 재시작 뒤 상인을 아직 소환하지 않은 상태여야 한다.
  - 절차: `/summon pomkotsmechs:mech_trader ~3 ~ ~`(NBT 없이) → 우클릭해 거래 화면 확인 → 두세 번 더 소환해 비교.
  - 기대: MATERIAL은 1~8개(무작위), CONSUMABLE은 항상 8개, FOOD는 소문자 "material"이 FOOD로 들어가 케이크 1개, BLUEPRINT는 풀이 비어 0개(entity/npc/trader/MechTraderEntity.java:261-284, 310-371). 가격은 모두 pom_coin. 기본 trader_pool.json은 빈 목록이라 데이터팩이 없으면 거래가 없다. 데이터팩을 바꾼 뒤 재시작 없이 다시 소환하면 이전 풀 그대로.
- [ ] **MS-130 터렛 대상 "hostile_mobs"** 🟡
  - 준비: `fixtures/missions/test/ms130_turret_hostile_mobs.json`(pmt01 두 대: `"hostile_mobs"`, `"hostile_mechs"`, NoAI 허스크와 pms01 미끼). 서바이벌, 체력이 넉넉한 상태.
  - 절차: start → `/data get entity @e[tag=ms130_hm,limit=1] Health`와 `@e[tag=ms130_hmech,limit=1]` 비교 → 서바이벌로 두 터렛 사이를 오가며 60초 관찰.
  - 기대: `"hostile_mobs"`는 HOSTILE_MOBS로 읽히지만(entity/monster/turret/BaseTurretEntity.java:64-77) 대상 선택에 그 분기가 없어 플레이어를 노린다. 허스크는 무시한다(109-122행, 기준선 메모). `"hostile_mechs"` 터렛은 pms01을 노리고 플레이어는 무시한다. 체력은 hostile_mechs 쪽만 1.5배(101-104행).
- [ ] **MS-131 레이더 목표 등록과 차원 표시(the_nether·the_end)** 🔴
  - 준비: `fixtures/missions/test/ms131_radar_register.json`. `/give @s pomkotsmechs:pomkots_datapad`(주 인벤토리에 있어야 함). 엔드에 떨어지지 않도록 크리에이티브.
  - 절차: start → 자동으로 네더(0.5,128,0.5) → 엔드(0.5,100,0.5) → 앵커로 이동하며 등록 → 종료 후 Datapad로 레이더 목표 목록 화면을 연다(X-18과 같은 경로).
  - 기대: 각 등록마다 "Registered radar target: MS131_N at …", "…MS131_E…", "…MS131_O…"(command/PomkotsCommands.java:606-626). 등록 차원은 명령 소스가 아니라 플레이어의 현재 차원이다(612행). 목록 표시는 "MS131_N : The Nether", "MS131_E : The End", "MS131_O : Over World"(client/gui/components/RadarTargetList.java:93, 114-121). 30틱의 같은 라벨 재등록(10칸 옆 좌표)도 "Registered…"를 출력하지만 목록은 바뀌지 않고 선택만 옮겨진다(items/datapad/PomkotsDatapadItem.java:237-247, 기준선 메모). Datapad가 없으면 "<이름> does not have a Pomkots Data Pad"이고 출력 표시라 채팅에 보인다. 26.3은 Datapad 목록 저장이 아이템 데이터 컴포넌트로 바뀌므로 재접속 후에도 목록이 남는지 확인.

### 기준선 메모 (MS)
- 아레나 상대 플레이어 측 저항·BGM 미적용: `misc/arena/core/state/BattleProcessor.java:50` 두 번째 분기도 `getChallengerEntity()`를 검사함. onExit/onCancel의 BGM 해제도 `getOpponentMechEntity() instanceof ServerPlayer`(BattleProcessor.java:226, 240)라 상대에게 적용되지 않음.
- 아레나 SE가 상대 플레이어에게 안 들림: `misc/arena/util/ArenaUtil.java:318` `getOpponentMechEntity() instanceof ServerPlayer`(기체는 ServerPlayer가 아님).
- OPENING 중 이탈 시 `cancelMatch` 후 return 없이 진행: `OpeningProcessor.java:37-42`.
- Free Match/Rank Match 구분 없음: `ArenaManager.java:104` `isFreeMatch` 미사용 → 프리매치도 레이팅·전적 변동.
- 디버그 출력 잔존: `ArenaUtil.java:252`(isNear), `ArenaReceptionistMenu.java:221`(기체명).
- 배틀필드 앵커 블록은 존재 검사만 하고 사용되지 않음: `ArenaManager.java:136`. 게이트 A/B는 스캔 순서상 처음 찾은 2개(`ArenaManager.java:205-206`), 매치 레벨은 컨트롤러가 아니라 요청 플레이어의 레벨(`ArenaManager.java:209`).
- 결과 화면 보상 슬롯은 `removed()` 미구현이라 닫으면 소실, 패자도 코인 최소 1개: `client/gui/arena/ArenaBattleResultMenu.java:80`.
- 아레나 NPC 풀(`arena_fighter_pool.json`)은 아레나 최초 생성 때만 복사(`ArenaSavedData.createArena`)되어 이후 JSON 변경이 기존 월드에 반영되지 않음.
- 스폰알로 소환한 접수원은 arenaId가 비어 상호작용 불가: `entity/npc/ArenaReceptionistEntity.java:89`.
- 큐브 모드 순환(Shift+우클릭)에 권한·크리에이티브 검사 없음: `block/PomkotsCubeBlock.java:90`. 보라 큐브 키는 debugMode여도 항상 소모(`PomkotsCubeBlockEntity.java:223`). 노랑 큐브는 `canStartConfiguredEncounter` 없이 시작하므로 chest.json 미등록 LootTable이면 알림 후 아무 일도 없음(`PomkotsCubeBlockEntity.java:186-195, 289-293`).
- 스캔 하이라이트 색이 현재 모드가 아니라 BE 클래스 기준: `client/renderer/scan/ScanBlockEntityHighlightRenderer.java:108`(파랑 큐브를 빨강 모드로 바꿔도 파랑 박스).
- `chest.json`이 존재하지 않는 미션 ID(`pomkotsmechs:yellow_cube_normal` 등, 정의 파일 없음)와 루트 테이블(`pomkotscube/base/red_boss_raid`, `chest.json:55,59`)을 참조.
- `/pomkots:raidstart`, `/pomkots:reset_boss_pos`는 권한 요구 없음(`command/PomkotsCommands.java:57-62, 78-83`). defense 분기는 반경 100 정육면체(약 800만 블록)를 동기 순회(`PomkotsCommands.java:662`). 레이드 owner 소실 부제는 일본어 하드코딩(`RaidControllerEntity.java:424`).
- 미션 결과 채팅 알림 없음: `mission/runtime/MissionManager.java:684` notifyResult 본문 주석. `updateTimerBar`(MissionManager.java:792)는 호출처 없음.
- CustomSpawner는 save/load에서 super 미호출, 누락 키는 0으로 읽혀 MaxMobs 미지정 시 아무것도 소환 안 함(`block/CustomSpawnerBlockEntity.java:50-75`). 소환 목록은 메모리에만 있어 재접속 후 기존 몹을 세지 않음.
- StructureSpawner `generated` 플래그 미저장 → 청크 재로드마다 재배치(`block/StructureSpawnerBlockEntity.java:21,59`).
- 에셋 마이그레이션 type이 small_structure/customnpcs가 아니면 버전을 올리지 않음(`misc/migration/AssetMigrationManager.java:163`), `migrateGeneral`(같은 파일 167)은 미사용. 기본 `assets.json`은 빈 배열.
- 인트로는 첫 접속이 아니라 "스코어가 이미 0인 재접속"에서만 표시: `survival/SurvivalInitActions.java:45-49`.
- GenericElevator/HorizontalGate 엔티티는 저장되지 않음(`GenericElevatorEntity.java:457`, `HorizontalGateEntity.java:209`) → 재접속 시 컨트롤러가 재생성하고 게이트는 닫힌 위치로 돌아감.
- 미사용 코드: `ElevatorEntityNormal`(참조 없음), `PlacementPreviewEntityManager` 호출부 주석(PomkotsMechsClient.java:680-685), `LostCitiesCompatible.getBGMState`는 항상 null.

### 기준선 메모 (MS 보강)
- owner_disconnect "suspend"가 "ignore"와 같다: 소유자 접속 종료 처리와 틱 처리 모두 "fail"만 검사한다(`mission/runtime/MissionManager.java:181, 325`). 타이머와 이벤트가 계속 진행된다(MS-90).
- `preserve_health_on_restore` false가 효과 없음: 복원 직전의 현재 체력을 읽어(`MissionManager.java:918`) true일 때 그 값을 다시 넣을 뿐이고(937행), 기동 시점 체력은 기록하지 않는다(`mission/event/MissionEventRegistry.java:823-834`). 어느 값이든 깎인 체력이 유지된다(MS-112).
- presentation의 `style`이 클라이언트에서 쓰이지 않는다: 서버는 전달하고(`MissionManager.java:775-784`, `MissionEventRegistry.java:1084`) `client/hud/MissionHudManager.java`는 저장만 하며 `client/hud/MissionPresentationHud.java`는 읽지 않는다(MS-96, MS-120).
- 성공 유예 중 도래한 이벤트는 건너뛰고 다시 실행되지 않는다(`MissionManager.java:355-376`에서 return). 유예가 이벤트 at_tick을 넘으면 해당 이벤트는 영영 실행되지 않는다(MS-105).
- `tracked_entity_dead`/`entity_dead`는 그룹 중 1개체만 죽어도 참이고 require_group_spawned 검사가 없다(`mission/event/MissionConditionRegistry.java:83-87`). 이름만 보면 전원 처치로 오해하기 쉽다(MS-91).
- allow_empty 기본값이 조건마다 다르다: all_tracked_entities_dead는 false(`MissionConditionRegistry.java:79`), spawn_sources_completed는 true(139행)(MS-93).
- Pmc01 수송기는 컨테이너를 만든 직후 생성원 완료로 간주된다(`entity/monster/carrier/Pmc01Entity.java:152, 374-376`). 컨테이너가 생성원(Pmc02)이 아니면 실제 투하 전에 spawn_sources_completed가 참이 될 수 있다(MS-110).
- 위치 해석 오류의 처리 방식이 이벤트마다 다르다: spawn_entities는 `resolveAllForSpawn`을 감싸지 않아 채팅 없이 로그만 남기고(`MissionEventRegistry.java:424-427`), position_marker는 채팅으로 알린다(1029-1034행)(MS-98).
- spawn_piloted_mech는 `show_marker`를 지원하지 않는다(spawn_mech·spawn_entities·spawn_transport_ship만 읽음, `MissionEventRegistry.java:205, 455, 634`).
- `dynamic_loaded_area.radius_chunks`는 16까지 허용되지만 16이면 (2x16+1)²=1089청크라 기본 인스턴스 한도 1024를 넘어 항상 실패한다(`mission/definition/MissionDefinitionRegistry.java:157`, `mission/support/MissionChunkManager.java:119-121, 232-236`)(MS-103).
- 추적 대상이 죽거나 사라지면 동적 로딩 영역이 갱신을 멈추고 마지막 청크를 미션 종료까지 유지한다(`MissionChunkManager.java:97-98`)(MS-103).
- `texture_color` 범위 검사가 없다: 정수를 그대로 기체에 넣고(`MissionEventRegistry.java:567, 625`) 렌더러가 `BASE_COLORS.get(i)`(9색)로 읽으므로 0~8 밖의 값은 렌더 중 예외가 날 수 있다(`client/model/parts/BasePartsItemModel.java:13, 35`, `client/renderer/Pmvc01EntityRenderer.java:58`).
- 보스 "Activated!!" 타이틀·보스 음악은 updateAiMode가 INACTIVE→다른 모드 전환을 볼 때만 나가는데, boot 완료와 instant 기동 모두 AI 모드를 직접 바꾸므로 나가지 않을 가능성이 높다(`entity/monster/boss/BaseBossEntity.java:226-228, 252-258, 689-710`). 1.20.1에서 먼저 실측해 기록(MS-112).
- 터렛 대상 `"hostile_mobs"`가 HOSTILE_MOBS로 읽히지만 대상 선택 분기가 없어 플레이어를 노린다(`entity/monster/turret/BaseTurretEntity.java:69, 109-122`)(MS-130).
- 라디오 초상의 `offset_x`/`offset_y`/`bust_up`은 entity_model에서만 쓰인다. player_model·texture에서는 무시되고, LivingEntity가 아니거나 없는 엔티티 ID는 아무것도 그리지 않는다(`client/hud/RadioCommunicationHud.java:147-239`)(MS-126).
- 레이드 `spawn_random`: `range_y`와 `snbt`를 쓰지 않는다. closed false는 위치 검사가 없어 블록 속·공중에 생길 수 있다(`entity/event/RaidControllerEntity.java:633-714`). spawn_targets가 비었거나 모드 엔티티가 하나도 없으면 빈 목록에서 무작위 선택을 해 예외가 날 수 있다(Utils.getEntityType은 모드 엔티티만 찾음, `util/Utils.java:591-600`). 같은 trigger_tick의 이벤트는 타임라인 맵에서 서로 덮어쓴다(`config/datapack/PomkotsDataPackManager.java:338-341`)(MS-128).
- 아레나 카메라 엔티티는 시점 복귀 후에도 제거되지 않고 수명 300틱까지 남는다(`misc/arena/util/ArenaUtil.java:335-354`, `misc/arena/core/ArenaCameraEntity.java:19`). VICTORY 카메라는 패자 쪽 플레이어만 승자를 비추므로 NPC 상대로 이긴 플레이어에게는 연출이 없다(`misc/arena/core/state/VictoryCeremonyProcessor.java:18-22`)(MS-127).
- 상인 풀: 카테고리 문자열은 대소문자를 구분하고 "BLUEPRINT"·"MATERIAL"·"CONSUMABLE" 외에는 모두 FOOD가 된다(`entity/npc/trader/MechTraderEntity.java:265-270`). 없는 아이템 ID는 공기로 들어간다(272-273행). 한 카테고리의 weight 합이 0이면 `nextInt(0)` 예외(388행). 풀은 게임 실행당 한 번만 만들어진다(134-137행). 기본 `trader_pool.json`은 빈 목록(MS-129).
- 컷씬 orbit의 `clockwise` 이름이 위에서 본 방향과 반대다: false가 동→남→서로 돌아 북쪽을 위로 본 평면도에서 시계 방향이다(`cutscene/CutsceneCameraEntity.java:108-109, 188, 251-252`)(MS-122).
- 이벤트 data는 로드 때 검사하지 않는다. 범위 밖 수치·없는 ID도 reload는 성공하고, 실행 시점에 조용한 실패가 된다(`MissionDefinitionRegistry.java` parseStage는 id·at_tick·type만 검사, 166-245행).
- 수송기 경로(flight_target·drop_trigger.position)는 `Context.resolve`를 거치므로 loaded_areas 밖이면 전용 검증 메시지 대신 일반 "A mission position (…) is outside loaded_areas" 메시지가 먼저 나온다(`MissionEventRegistry.java:1186-1197, 1261-1273`).
- 미션이 만든 기체·파일럿은 저장되지 않는다(`mission/event/MissionPilotedMechSpawner.java:53, 100` setShouldSave(false)). 재접속·재시작 뒤에는 사라진다.
- 레이더 목표를 같은 라벨로 다시 등록하면 "Registered radar target"을 출력하지만 좌표·차원은 바뀌지 않고 선택 위치만 옮긴다(`items/datapad/PomkotsDatapadItem.java:237-247`, `command/PomkotsCommands.java:621-625`)(MS-131).
- 보스 단계 드롭은 비율이 단계 4(80% 이상)로 떨어질 때는 나오지 않고, 다운 중에 받은 피해는 단계 판정 자체를 건너뛴다(`BaseBossEntity.java:316-331`)(MS-111).

### 업그레이드 고위험 포인트 (MS)
- `client/hud/MissionTargetMarkerHud.java`: Tesselator/BufferBuilder/RenderSystem 직접 사용 삼각 마커. 26.x 렌더 파이프라인 전환으로 재작성 필요.
- `client/hud/RadioCommunicationHud.java`, `MissionPresentationHud.java`, `MissionObjectiveHud.java`, `MissionAlertOverlay.java`: GuiGraphics·PoseStack Z(900/1000)와 엔티티 모델 초상 렌더. HUD 등록(ClientGuiEvent.RENDER_HUD) 방식도 변경.
- `client/renderer/scan/*`, `mixin/LevelRendererMixin.java`: RenderType 커스텀, depthTest 끄고 renderLineBox 사용, renderLevel TAIL 주입. 26.x LevelRenderer 구조 변경 영향이 가장 큼.
- `mixin/CameraMixin.java`, `cutscene/CutsceneCameraEntity.java`, `misc/arena/core/ArenaCameraEntity.java`, `client/misc/ClientCutsceneCamera.java`: SetCamera 패킷 + Camera mixin으로 시점 강제. Camera 시그니처와 카메라 엔티티 처리 변경 영향.
- `mixin/MusicManagerMixin.java`, `client/sound/PomkotsBGMManager.java`: MusicManager 내부 구조 변경 시 바닐라 음악 억제가 깨짐.
- `mixin/ElevatorCollisionMixin.java`(Level.getEntityCollisions), `client/misc/ClientElevatorRider.java`: 충돌·이동 처리 변경에 민감, 플랫폼 낙하 위험.
- `mixin/LivingEntityMixin.java`, `entity/event/RaidObjectiveEntity.java`(hurt 오버라이드): 26.x hurt(ServerLevel, DamageSource, float)·드롭 메서드 시그니처 변경.
- `PomkotsMechs.java`/`PomkotsMechsClient.java` 패킷(radio_*, mission_*, cutscene_*, aros/aroe, arr, asm, aspp/arpp, gsf, so, bs, udp): FriendlyByteBuf 문자열 ID 방식 → CustomPacketPayload/StreamCodec 전면 재작성.
- `client/gui/arena/ArenaReceptionistMenu/Screen.java`, `ArenaBattleResultMenu/Screen.java`, `client/gui/narration/*`: MenuRegistry.ofExtended + FriendlyByteBuf 메뉴 데이터, Screen/GuiGraphics API, blit 시그니처 변경.
- `mission/runtime/MissionSavedData`, `misc/arena/dto/ArenaSavedData.java`: SavedData가 Codec 기반 SavedDataType으로 바뀜. 기존 `pomkotsmechs_missions`/`pomkotsmechs_mech_arena` 저장 호환 필요.
- 모든 NBT 설정형 BE(`block/PomkotsCubeBlockEntity`, `EntitySpawner/CustomSpawner/StructureSpawner/CommandExecutor/PomkotsLever`, `mission/MissionAnchorBlockEntity`, `block/elevator/*Controller*`, `block/arena/ArenaGateBlockEntity`, `block/migration/AssetAnchorBlockEntity`): load/saveAdditional → ValueInput/ValueOutput 전환. `NbtUtils.writeBlockPos` 형식 변경(1.20.5+ int 배열)으로 엘리베이터/게이트 오프셋 기존 데이터 해석 주의.
- `MissionEventRegistry.java` drop_item(`stack.setTag`), `ArenaReceptionistMenu.java` 키카드 `getTag()`, `PomkotsDatapadItem`(아레나 요청·복귀 위치), PersonalPomkotsCube 회수 아이템: 아이템 NBT → 데이터 컴포넌트.
- 데이터 폴더명: `data/pomkotsmechs/loot_tables/pomkotscube`→loot_table, `advancements/pomkots_mechs/arena_*·raid_01`→advancement, `tags/entity_types/scan_targets.json`·`tags/blocks/scan_targets.json`→entity_type/block. 미이동 시 큐브 루트·업적·스캔 대상이 조용히 사라짐.
- `config/definition/PomkotsDefinitionManager.java`, `PomkotsDataPackManager`: 리소스 스캔·Component.Serializer JSON 파싱(26.x에서 Codec 기반)과 ResourceLocation 생성자 변경.
- `command/PomkotsCommands.java`: Brigadier 인자(ResourceLocationArgument 등)·권한 레벨 API 변경, `raidstart` 무권한 유지 여부 결정 필요.
- `misc/arena/core/state/BattleProcessor.java`·`ElevatorEntity` 탑승(startRiding mech→elevator): 탑승/승객 위치 계산과 입력 처리 변경 영향.
- GeckoLib 애니메이션 엔티티/BE(큐브, 레버, 엘리베이터, 게이트, 셸터, 수송선, 접수원): GeckoLib 26.x 대응 버전의 GeoRenderer API 변경.
