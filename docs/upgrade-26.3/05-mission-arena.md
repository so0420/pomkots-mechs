# 05. 미션·아레나·이벤트·월드 시스템 (MS-xx)

> 기준: 브랜치 `1.20.1` (커밋 `d3b3f76`, mod 0.0.1-alpha.8, MC 1.20.1). 범례와 결과 기록 방법은 [README](README.md) 참고.
> 기대 결과는 **코드 분석 기반**이며 1.20.1 실기 확인 전이다. 이 파일 끝의 "기준선 메모"는 현재 코드의 버그성 동작으로, 업그레이드 후 회귀로 오인하지 말 것.

> 1.20.1(Architectury Fabric/Forge) → 26.3 포팅 후 수동 회귀 테스트. 공통 준비: 크리에이티브 싱글월드(치트 ON, OP 4), 언어 English(번역키 표시 확인용). 블록/아이템은 실험 탭 "item_group_zzexperimental" 또는 `/give @s pomkotsmechs:<id>`.
> 외부 정의 파일 위치: `<게임폴더>/config/pomkotsmechs/{missions,cutscenes,radio}`. 정의 ID는 `pomkotsmechs:<상대경로>`(예: `pomkotsmechs:samples/basic_sample`). BE/엔티티 NBT 키 접두사는 `pomkotsmechs`(예: `pomkotsmechsCubeMode`).
> 26.x에서 `/setblock … {NBT}` 문법은 유지되지만 BE 저장 API가 바뀌므로, NBT로 설정하는 항목은 설정값이 실제로 읽히는지까지 확인한다.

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
  - 기대: 0틱: 우상단 HUD(0.8배, 폭 190) "MISSION  Basic External Definition Sample" / "Wait for the sample sequence to complete" / "10s"부터 감소. 5틱: 하단 중앙 420x84 라디오 패널(화자 "Sample Operator", 64px 플레이어 모델 초상 efe.png, "External radio definitions are working correctly.") + 열림/닫힘 SE. 50틱: 페이드 후 앵커+2 중심 반경 6·높이 2.5 반시계 궤도 컷씬 60틱 → 원 시점·회전 복귀. 140틱: 중앙 430x64 "MISSION COMPLETE"/"The external definition sample completed successfully" 60틱. 채팅 "OK <이름> success". HUD 소멸, list 비어 있음.
- [ ] **MS-06 [E2E] 전투형 커스텀 미션(스폰→섬멸→아이템 회수→목적지)** 🔴
  - 준비: `config/pomkotsmechs/missions/test/e2e.json` 작성: version 1, loaded_areas 앵커 ±48, stages ①"combat"(time_limit_ticks 2400, events at_tick 1 `pomkotsmechs:spawn_entities` group "g1" entries[{entity:"minecraft:zombie",count:3,position:{type:"anchor",x:5,y:0,z:0}}], success `pomkotsmechs:all_tracked_entities_dead` group "g1") ②"recover"(at_tick 1 `pomkotsmechs:drop_item` group "key", item{id:"minecraft:diamond"}, position 앵커+(0,1,8); success `pomkotsmechs:tracked_item_acquired` group "key") ③"return"(success `pomkotsmechs:player_reached` position 앵커+(0,0,-10) radius 3). `/pomkots:mission reload`.
  - 절차: `/pomkots:mission start @s pomkotsmechs:test/e2e "say OK" "say NG"` → 좀비 3마리 처치 → 다이아 줍기 → 지점 이동.
  - 기대: ① HUD "TARGETS 3"→0, 좀비 위 빨강(210,4,2) 삼각 마커(화면 밖이면 가장자리 화살표), 좀비 드롭/XP 없음, 전멸 후 약 20틱 유예 뒤 다음 스테이지. ② 다이아 위 0.7x2.5 화살표 패널, "ITEM PENDING"→"ITEM ACQUIRED". ③ 청록(26,255,230) 영역 마커와 "DESTINATION", 도달 시 마커 12틱 닫힘 + 패널 닫힘 SE. 완료 후 "OK".

### 시작·종료 규칙
- [ ] **MS-07 중복 시작/참가 거부** 🟢
  - 준비: MS-05 미션 실행 중.
  - 절차: 같은 명령으로 다시 start. 이어서 `allow_concurrent_instances:false`로 바꿔 reload, 멀티에서 다른 플레이어로 같은 미션 start.
  - 기대: 1회차: 이미 참가 중이라 거부. 2회차: "The same mission is already running".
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
  - 준비: 샘플 success ticks를 400으로 바꿔 reload.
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
  - 준비: 이벤트 `{"type":"pomkotsmechs:mission_effect","at_tick":20,"sound":{"id":"pomkotsmechs:se_alert"},"screen_shake":{"intensity":5,"duration_ticks":40},"alert_overlay":{}}` 추가.
  - 절차: 1인칭과 3인칭(F5)에서 각각 미션 시작.
  - 기대: 경보 SE(같은 차원만). 1인칭은 화면 흔들림, 3인칭은 HUD 흔들림. 전체화면 빨강(#FF1800, max_alpha 0.32) 펄스 100틱·주기 20틱·가장자리 페이드 5. 범위 밖 값(sound.volume>16, pitch>4, intensity>20, duration_ticks>1200)이나 세 효과 모두 없음은 정의 오류.
- [ ] **MS-19 bgm set/unset** 🔴
  - 준비: at 1 `{"type":"pomkotsmechs:bgm","action":"set","state":"battle_boss"}`, 이후 unset 이벤트.
  - 절차: 바닐라 음악 재생 중 미션 시작.
  - 기대: 바닐라 음악 정지(MusicManagerMixin), 보스전 BGM 40틱 페이드인(볼륨 0.5). unset/종료 시 페이드아웃 후 바닐라 음악 재개.
- [ ] **MS-20 teleport_players** 🟡
  - 준비: 이벤트 teleport_players position 앵커+(0,0,20). 기체(pmvc01) 탑승/도보 두 경우.
  - 절차: 미션 시작.
  - 기대: 참가자 전원 지정 좌표로 이동, 탑승 중이면 탑승물째 이동하고 하차하지 않음.
- [ ] **MS-21 command 이벤트** 🟢
  - 준비: `{"type":"pomkotsmechs:command","at_tick":5,"command":"setblock ~ ~3 ~ minecraft:gold_block"}`.
  - 절차: 미션 시작.
  - 기대: 서버 소스(기본 권한 4, 출력 억제)로 실행되어 블록 설치.
- [ ] **MS-22 position_marker** 🔴
  - 준비: 이벤트 position_marker group "p", position 앵커+(0,0,15), display_height 10, hostile true.
  - 절차: 미션 시작 후 주위를 둘러봄.
  - 기대: 해당 위치에 빨강 삼각 마커, 화면 밖이면 가장자리 화살표. display_height가 -128~256 밖이면 정의 오류.
- [ ] **MS-23 spawn_piloted_mech (wingman)** 🔴
  - 준비: 이벤트 spawn_piloted_mech group "w", position 앵커+(4,0,0), pilot{license:"advanced",role:"wingman",master:"owner"}, mech{parts:{head,body,arms,legs,generator,booster 아이템 ID}}.
  - 절차: 미션 시작 후 이동.
  - 기대: 파일럿 탑승 기체 생성, owner 추종, 마커 녹색(0,210,105). 기체 isBroken도 tracked 사망으로 판정.
- [ ] **MS-24 spawn_mech broken/locked** 🟡
  - 준비: 이벤트 spawn_mech group "m", mech{broken:true,locked:true,parts:{…}}.
  - 절차: 미션 시작 후 기체 우클릭.
  - 기대: 파손 상태 기체 생성, 잠금으로 탑승 불가. 종료 시 cleanup_policy에 따라 제거.
- [ ] **MS-25 activate_entities (보스 기동)** 🟡
  - 준비: 앵커 반경 40 안에 비활성 base_boss 계열 보스(MS-54 방식). 이벤트 activate_entities base_class "base_boss", activation_mode "boot", on_failure "restore".
  - 절차: 미션 시작 → 일부러 실패.
  - 기대: 보스 기동 후 참가자에게 초기 헤이트 50. 실패 시 위치/비활성 상태 복원.
- [ ] **MS-26 spawn_transport_ship + 제어 + 도착/정지 조건** 🔴
  - 준비: 물길이 있는 맵. spawn_transport_ship group "ship", route.waypoints [{id:"a",…},{id:"b",…}], 다음 tick `transport_ship_control` move_to "b". success `transport_ship_reached` group "ship" waypoint "b", failure `transport_ship_stuck` ticks 200.
  - 절차: 미션 시작 / 다른 회차에서 경로를 블록으로 막음.
  - 기대: 수송선(12x6)이 수면을 따라 속도 0.35·선회 2°/틱 이동, 반경 4 이내 도착 시 성공. 막히면 200틱 후 실패. 파괴 시 destroy 애니메이션.
- [ ] **MS-27 elevator_control / gate_horizontal_control** 🔴
  - 준비: MS-61·MS-64 설치(ID "lift1", "gate1"). 이벤트 `{"type":"pomkotsmechs:elevator_control","action":"start","controller_id":"lift1"}`, `{"type":"pomkotsmechs:gate_horizontal_control","action":"toggle","controller_id":"gate1"}`.
  - 절차: 컨트롤러 청크가 로드된 상태에서 미션 시작.
  - 기대: 엘리베이터가 반대 끝으로 이동, 게이트가 하강→슬라이드→상승으로 열림. 컨트롤러가 미로드/ID 불일치면 "Elevator could not be started: lift1" 등으로 미션 실패.
- [ ] **MS-28 sequences · hud_progress(tracked_entity_health)** 🟢
  - 준비: MS-06 combat에 `hud_progress:{type:"tracked_entity_health",group:"g1"}`, sequences[{trigger:{type:"pomkotsmechs:tracked_entity_health_below",group:"g1",ratio:0.5},events:[{after_ticks:0,type:"pomkotsmechs:radio",message:"pomkotsmechs:samples/basic_welcome"}]}].
  - 절차: 좀비 한 마리를 절반 이하 체력으로.
  - 기대: HUD "HP x / y" 표시, 50% 미만이 되는 순간 라디오가 1회만 재생.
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
  - 준비: `radio/test/p.json`: portrait type "texture" 1개, "entity_model"(minecraft:zombie) 1개, text duration 10과 5000.
  - 절차: reload 후 각각 play.
  - 기대: 64px 영역에 텍스처/엔티티 모델 렌더. duration 20~1200 clamp(10→20, 5000→1200틱). texts 65개 이상이면 정의 오류.

## 컷씬
- [ ] **MS-36 play_pos orbit 컷씬** 🔴
  - 준비: MS-01 완료, F5 3인칭 상태.
  - 절차: `/pomkots:cutscene play_pos @s pomkotsmechs:samples/basic_orbit ~ ~ ~`.
  - 기대: 시작 페이드(in 10/hold 14) 후 1인칭 강제·카메라 전환, 반경 6/높이 2.5 반시계 2°/틱 60틱, 종료 페이드(6/2) 후 원래 F5 시점으로 복귀(회전 5틱 블렌드). 기체 HUD 숨김.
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
  - 준비: 닫힌 실내에 `/setblock ~3 ~ ~ pomkotsmechs:pomkotscube_yellow{LootTable:"pomkotsmechs:pomkotscube/scattered/loot_yellow_mini"}`.
  - 절차: 우클릭 → 나온 몹 5마리 전멸.
  - 기대: openfail 애니 → 10틱 노란 alert → 50틱 후 "Sweep Mission", 보스바 "Target Monsters: n/5". 전멸 시 "Mission Complete!!", 업적 raid_01, 큐브 `pomkotsmechsCubeMode` 0(Blue)로 바뀌어 열면 루트. 2400틱 초과 시 실패.
- [ ] **MS-48 Red 큐브 키 요구** 🔴
  - 준비: `/setblock ~3 ~ ~ pomkotsmechs:pomkotscube_red{LootTable:"pomkotsmechs:pomkotscube/scattered/loot_red"}`, `/give @s pomkotsmechs:cubekey 2`.
  - 절차: ① 맨손 우클릭 ② cubekey 들고 우클릭.
  - 기대: ① "The cube is locked... Need to get a Cube Key(red)." ② 키 1개 소모(설정 debugModeEnabled면 미소모), 빨강 alertred 후 boss 레이드(bossbox).
- [ ] **MS-49 Purple 큐브 키 요구** 🔴
  - 준비: `…pomkotscube_purple{LootTable:"pomkotsmechs:pomkotscube/scattered/loot_yellow"}`, `/give @s pomkotsmechs:cubekey_purple`.
  - 절차: 맨손 → 키 들고 우클릭.
  - 기대: 맨손: "…Need to get a Cube Key(purple)." 키: 항상 1개 소모 후 레이드.
- [ ] **MS-50 activate 타입: 주변 비활성 보스 필요** 🔴
  - 준비: `…pomkotscube_red{LootTable:"pomkotsmechs:pomkotscube/scattered/loot_red_activate"}`. 보스 없음 → 이후 MS-54로 비활성 보스 배치.
  - 절차: cubekey 들고 우클릭(보스 없음/있음).
  - 기대: 없음: "No bosses around chest..." 키 미소모. 있음: 보스 boot, "Boss Awaken!", 1200틱 안에 처치 못 하면 `pomkots:reset_boss_pos`로 보스 위치 복원.
- [ ] **MS-51 미션 타입 큐브(chest.json mission)** 🔴
  - 준비: `config/pomkotsmechs/missions/yellow_cube_normal.json` 작성(샘플 복사) 후 reload. `…pomkotscube_red{LootTable:"pomkotsmechs:pomkotscube/test/phase_d_yellow_normal"}`.
  - 절차: cubekey 들고 우클릭 후 완료까지 대기.
  - 기대: 큐브 위치를 앵커로 미션 시작, 성공 시 큐브 Blue 전환·활성 미션 해제. 정의 파일이 없으면 시작 안 됨(기준선 메모).
- [ ] **MS-52 Personal Pomkots Cube 소유자·스패너 회수** 🔴
  - 준비: `/give @s pomkotsmechs:personal_pomkots_cube`, `/give @s pomkotsmechs:pomkots_spanner`. 멀티 2인.
  - 절차: A 설치·보관 → B 우클릭 → A 스패너 우클릭 → 재설치.
  - 기대: 54칸. B: "Only the owner can use this Personal Pomkots Cube." A: ANVIL_BREAK 소리와 함께 내용 보존 아이템으로 회수, 스패너 내구도 1 감소. 재설치 시 내용 유지.

## 기믹 블록
- [ ] **MS-53 Entity Spawner** 🔴
  - 준비: `/setblock ~ ~ ~5 pomkotsmechs:entity_spawner{pomkotsmechsTargetEntityTypeID:"pomkotsmechs:pms02",pomkotsmechsHealthModifier:2.0f}`.
  - 절차: 설치 후 대기 → 몹 처치 → `/time add 24000` → 대기.
  - 기대: 로드 직후 1회 소환(체력 2배), 200틱마다 체크해 SpawnIntervalDays(1) 경과 후 재소환, 플레이어가 MaxDistance 400 밖이면 미소환. pomkotsmechs 외 ID는 무시. 파괴 불가.
- [ ] **MS-54 Entity Spawner 보스 비활성 소환** 🔴
  - 준비: `…entity_spawner{pomkotsmechsTargetEntityTypeID:"<base_boss 계열 보스 ID>",pomkotsmechsActivateBoss:0b}`.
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
  - 준비: `/gamerule pomkotsmechsMapEditMode true` → `/setblock ~ ~ ~2 pomkotsmechs:place_holder`.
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
