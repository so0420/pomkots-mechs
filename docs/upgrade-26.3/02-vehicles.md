# 02. 플레이어 기체 (V-xx)

> 기준: 브랜치 `1.20.1` (커밋 `d3b3f76`, mod 0.0.1-alpha.8, MC 1.20.1). 범례와 결과 기록 방법은 [README](README.md) 참고.
> 기대 결과는 **코드 분석 기반**이며 1.20.1 실기 확인 전이다. 이 파일 끝의 "기준선 메모"는 현재 코드의 버그성 동작으로, 업그레이드 후 회귀로 오인하지 말 것.

대상: 1.20.1 → 26.3 업그레이드. 범위: entity/vehicle 전체, client/input, PomkotsHud, 기체 관련 client/misc, 기체·콕핏·파츠 렌더러, 탑승 관련 mixin, 소환 아이템.
공통 준비(따로 적지 않으면 적용): 크리에이티브 + 슈퍼플랫 + `/gamerule doMobSpawning false`(26.3: `spawn_mobs`), 설정(config) 기본값. "Rusty 기체" = 크리에이티브 탭 "Pomkots Mechs (Spawn Items)"의 Rusty 캡슐을 던져서 Pmvc01 소환.
적 더미: `/summon minecraft:husk ~ ~ ~10 {NoAI:1b}` (NoAI 몹은 록온과 데미지 확인용).

### 기본 조작 키 (UserInteractionManager.java, 키 카테고리 "Pomkots-Bots")
> 2026-12-25에 기본값을 바꿨다. 아래 절차에 남아 있는 옛 기본 키는 J→우클릭, K→좌클릭, P→E, O→Q, U→가운데 버튼, N→F, M→G, H→R로 읽는다. 기본값이 같은 바닐라 키(공격·사용·블록 선택·인벤토리·버리기·보조 손 전환·빠른 동작)는 탑승 중에는 눌리지 않고 메카 키만 눌린다(MechKeyPriority). 이미 저장된 options.txt의 키 설정은 그대로 남으므로 새 기본값은 새로 설치하거나 "초기화"를 눌렀을 때 적용된다.

| 기능 | 기본 키 | 같이 동작하는 바닐라 키 | 비고 |
|---|---|---|---|
| 이동 | — | W/A/S/D (player.input) | 전용 키 매핑 없음(DELETE 자리표시) |
| 회피(EVASION) | L | 달리기(Ctrl) | 회피 후 대시(부스트) 상태 |
| 점프/상승(JUMP) | B | 점프(Space) | 공중에서 누르고 있으면 수직 부스트 |
| 오른팔 무기 | 우클릭 | 사용 키 | 메카 키를 다른 키로 바꿔도 바닐라 사용 키로 발사된다 |
| 왼팔 무기 | 좌클릭 | 공격 키 | 탑승 중 엔티티 공격은 막힘 |
| 오른어깨 무기 | E | — | 구형 기체에서는 멀티락 |
| 왼어깨 무기 | Q | — | |
| 록온(LOCK) | 가운데 버튼 | — | consumeClick. Pmvc01은 스캔/하드락. 도보 중 누른 클릭은 버려진다 |
| 모드 전환(MODE) | Y | — | consumeClick. 메인/서브 |
| 확장1 / 확장2 | F / G | — | Pmvc01 EXT1(슬롯 10) / EXT2(슬롯 11) |
| 리로드(RELOAD) | R | — | R+무기키=리로드, R+EXT=GERWALK, R+가운데 버튼/쉼표=윙맨 |
| 수리(REPAIR) | , (쉼표) | — | 키를 뗄 때 동작 |
| 하차 | — | Shift(웅크리기) | |
| 기체 메뉴(mech_menu) | I | 인벤토리 키 | Pmvc01 탑승 중. 인벤토리 키가 기본값(E)이면 오른어깨 무기와 겹쳐 탑승 중에는 열리지 않으므로 전용 키 I로 연다(2026-12-26 추가) |

### 소환 방법 요약
| 기체 | 엔티티 ID | 아이템/방법 |
|---|---|---|
| PMV01 | pomkotsmechs:pmv01 | corestone_pmv01 (1회용) |
| PMV01B | pomkotsmechs:pmv01b | corestone_pmv01b |
| PMV02 | pomkotsmechs:pmv02 | corestone_pmv02 |
| PMV03 | pomkotsmechs:pmv03 | corestone_pmv03 |
| PMVC01 | pomkotsmechs:pmvc01 | mech_capsule 프리셋 7종(Spawn Items 탭), mech_capsule2(저장형), corestone_pmvc01(빈 기체) |
| PMV03P | pomkotsmechs:pmv03p | /summon만 가능 |
| PMVT01 | pomkotsmechs:pmvt01 | /summon만 가능 (turret01 아이템은 PMVT01이 아니라 몬스터 Pmt01을 소환) |


## 플레이어 기체 (V)


### 소환·회수

- [ ] **V-01 코어스톤으로 PMV01 소환, 1회용** 🔴
  - 준비: `/give @s pomkotsmechs:corestone_pmv01`
  - 절차: 빈 땅에서 우클릭하고, 같은 아이템으로 다시 우클릭한다
  - 기대: 처음에는 플레이어 위치에 pmv01이 나타나고 아이템에 NBT `pomkotsmechs:corestone:used`=true가 붙는다. 두 번째는 fail로 아무 일도 없다(CoreStone*Item.use)
- [ ] **V-02 코어스톤 나머지 종류 소환** 🔴
  - 준비: `/give @s pomkotsmechs:corestone_pmv01b`, `corestone_pmv02`, `corestone_pmv03`, `corestone_pmvc01` 각각
  - 절차: 각각 우클릭한다
  - 기대: 차례로 pmv01b, pmv02, pmv03(높이 10의 대형), 파츠 없는 빈 pmvc01이 나타난다. 빈 pmvc01은 탑승은 되지만 canWork=false라 움직이지 않는다
- [ ] **V-03 코어스톤으로 기체를 때려 회복** 🟡
  - 준비: pmv01과 pmv02를 소환하고 `/damage @e[type=pomkotsmechs:pmv02,limit=1] 50`
  - 절차: corestone_pmv01, corestone_pmv02를 들고 각 기체를 좌클릭한다
  - 기대: PMV01 코어스톤은 모든 PomkotsVehicleBase를 +20 회복하고 재생 효과를 준다. PMV02/PMV03 코어스톤은 자기 타입에만 효과가 있다. PMVC01 코어스톤은 회복하지 않는다
- [ ] **V-04 corestone_pmb01은 기능 없음(기준선)** 🟢
  - 준비: `/give @s pomkotsmechs:corestone_pmb01`
  - 절차: 우클릭한다
  - 기대: 아무 일도 일어나지 않는다(1.20.1과 같아야 한다)
- [ ] **V-05 메크 캡슐 투척으로 프리셋 소환** 🔴
  - 준비: Spawn Items 탭의 Rusty 캡슐 1개, 서바이벌 모드
  - 절차: 벽 바로 앞 지면에 던진다
  - 기대: 속도 1.5로 날아가 착탄하면 POOF/EXPLOSION 파티클과 폭발음이 나고, 파츠가 장착된 pmvc01이 벽에 끼지 않게 보정된 위치에 나타난다. 서바이벌에서는 캡슐이 소모된다(크리에이티브는 유지)
- [ ] **V-06 캡슐 프리셋 7종** 🔴
  - 준비: Spawn Items 탭의 Rusty/Deneb/Altair/Vega/Sirius/Aldebaran/Muknvali 캡슐
  - 절차: 각각 던지고 탑승한 뒤 E로 메뉴를 열어 슬롯을 확인한다
  - 기대: 7종 모두 서로 다른 외형으로 소환된다. 예: Rusty = rusty 머리/몸통/팔/다리, shiga, narita, shakuji, tenpou, kawasemi×2, protosbunit, circuitsoftlock, magazinerifle 32, magazinemissile 12×2, pellet 64
- [ ] **V-07 캡슐 아이템 색상(tint)** 🔴
  - 준비: Rusty 등 서로 다른 캡슐 여러 개를 인벤토리에 둔다
  - 절차: 인벤토리와 손에 든 모습을 본다
  - 기대: 캡슐마다 NBT PrimaryColor(tint 0)와 SecondaryColor(tint 1) 색으로 칠해진다. mech_capsule2는 tint0이 회색 0xADADAD, tint1이 비었을 때 흰색, 저장했을 때 녹색 0x7DFF70이다(PomkotsMechsClient.java:416-449)
- [ ] **V-08 저장형 캡슐에 기체 저장** 🔴
  - 준비: `/give @s pomkotsmechs:mech_capsule2`, Rusty 기체(탄약을 조금 쓴 상태)
  - 절차: 캡슐을 들고 기체를 우클릭한다
  - 기대: 기체 엔티티가 사라지고 아이템 이름에 녹색 " (Saved)"가 붙는다. Pmvc01.interact는 mech_capsule2를 PASS로 넘겨 탑승하지 않는다
- [ ] **V-09 저장형 캡슐에서 소환** 🔴
  - 준비: 바로 앞 항목에서 저장한 캡슐
  - 절차: 20블록 안의 블록을 바라보고 우클릭하고, 바로 다시 우클릭한다
  - 기대: 바라본 위치에 기체가 원래 파츠, 탄약, 연료, 색상 그대로 나타난다. 쿨다운은 10틱이다
- [ ] **V-10 아이템 없는 기체는 /summon으로 소환** 🟡
  - 준비: —
  - 절차: `/summon pomkotsmechs:pmv03p ~ ~ ~5`, `/summon pomkotsmechs:pmvt01 ~ ~ ~5`
  - 기대: 둘 다 모델이 렌더링되고 탑승할 수 있다
- [ ] **V-11 turret01 아이템은 몬스터 터렛을 소환(기준선)** 🟢
  - 준비: `/give @s pomkotsmechs:turret01`, 20블록 안에 네더라이트 블록
  - 절차: 네더라이트 블록을 바라보고 우클릭한다
  - 기대: 탈 수 있는 Pmvt01이 아니라 적 몬스터 Pmt01이 나타나고 아이템이 소모된다

### 탑승·하차 공통

- [ ] **V-12 탑승과 승객 수** 🟡
  - 준비: pmv01, pmv03p
  - 절차: 빈 기체를 우클릭하고, 두 번째 플레이어(멀티)도 같은 기체를 우클릭한다
  - 기대: 운전자가 없으면 탑승한다. 승객 오프셋은 2.5(pmvc01 3.75, pmv03 5)다. 일반 기체는 1명, pmv03p는 승객이 있어도 2명까지 탄다
- [ ] **V-13 하차 위치와 하차 직후 무적** 🟡
  - 준비: pmv01에 탑승한 상태
  - 절차: Shift로 내리고 바로 근처 몹에게 맞는다
  - 기대: 기체 바운딩박스 위(maxY)로 내리고, 40틱 동안 무적이다. 록온은 모두 해제된다. 기체가 죽는 중에 내리면 mayfly=true가 된다
- [ ] **V-14 탑승 중 플레이어 무적** 🔴
  - 준비: 서바이벌, pmv01 탑승, 좀비 3마리 소환
  - 절차: 좀비에게 맞고, 용암 근처로 이동한다
  - 기대: 탑승한 플레이어의 hurt가 항상 false를 반환해 체력이 줄지 않는다(LivingEntityMixin.onHurt)
- [ ] **V-15 탑승 중 바닐라 조작 차단** 🔴
  - 준비: pmv01 탑승, 손에 블록과 활
  - 절차: 블록 좌클릭(채굴), 블록 우클릭, 아이템 사용, 몹 우클릭/좌클릭을 해 본다
  - 기대: 모두 아무 일도 없고 팔도 휘두르지 않는다(MultiPlayerGameModeMixin, LocalPlayerMixin.swing). 좌·우클릭은 기체 무기로만 쓰인다
- [ ] **V-16 탑승자 좌석 위치 렌더링** 🔴
  - 준비: pmv01, pmv02, pmv03p(2명), pmvc01 Rusty
  - 절차: F5 3인칭으로 바꾸고 걷기와 회피를 한다
  - 기대: 플레이어 모델이 기체의 head(또는 seat1/seat2) 본 위치를 따라간다(BotDriverRenderer). pmvc01에 전신 커버 머리를 달면 1블록 아래로 내려 숨는다
- [ ] **V-17 바닐라 HUD 숨김** 🔴
  - 준비: pmv01, pmv02, Rusty 기체
  - 절차: 각각 타고 화면을 본다
  - 기대: pmv01은 핫바, 바닐라 십자선, 체력, 탈것 체력, 점프 게이지, 경험치 바, 아이템 이름을 모두 숨긴다(GuiMixin). pmv02는 핫바만 보인다. pmvc01은 Amagi/Shoutou 장착 또는 빌드 모드일 때만 핫바가 보인다
- [ ] **V-18 기체 낙하 데미지 없음과 자기 공격 무시** 🟢
  - 준비: pmv01 탑승
  - 절차: 30블록 높이에서 떨어지고, 그레네이드를 발밑에 쏜다
  - 기대: 낙하 데미지가 없고, 운전자 자신의 공격으로는 피해를 입지 않는다
- [ ] **V-19 비탑승 시 록온 해제** 🟡
  - 준비: pmv01 탑승 후 P로 멀티락 중
  - 절차: Shift로 내린다
  - 기대: 모든 록온 마커가 사라지고 서버 쪽 록온도 해제된다(UserInteractionManager)

### 구형 기체 공통 이동 (PomkotsVehicleBase: pmv01/01b/02/03)

- [ ] **V-20 WASD 걷기와 시점 회전** 🔴
  - 준비: pmv01 탑승
  - 절차: W/A/S/D로 움직이고 마우스로 둘러본다
  - 기대: 걷기 속도는 0.5이고 입력의 0.5배가 반영된다. 기체의 몸과 머리가 플레이어 yaw를 따라가고 pitch는 0.5배다(PomkotsVehicleBase.travel:294-320)
- [ ] **V-21 회피와 대시** 🔴
  - 준비: pmv01 탑승
  - 절차: A를 누른 채 L(또는 Ctrl)을 누르고, 그대로 계속 이동한다
  - 기대: 입력 방향으로 크기 0.475×15(=7.125)의 속도가 한 번에 더해져(push) 빠르게 미끄러지듯 이동하고(위치 순간이동은 아님) evasion 애니메이션이 나온다. Action(15,0,10)이라 쿨 15틱이다. 이후 멈출 때까지 대시 상태로 속도 1.5와 dash 애니메이션이 유지된다
- [ ] **V-22 점프** 🔴
  - 준비: pmv01 탑승
  - 절차: B(또는 Space)를 짧게 누른다
  - 기대: 6틱 차지 후 점프 속도 2로 뜬다. Action(10,6,4)이고 jump 애니메이션이 나온다
- [ ] **V-23 공중 수직 부스트와 에너지** 🟡
  - 준비: pmv01 탑승
  - 절차: 공중에서 B를 계속 누르고, 에너지가 바닥난 뒤에도 누른다
  - 기대: 틱당 에너지 5를 쓰며 가속 0.3으로 최대 0.7까지 상승한다. 에너지가 부족하면 상승하지 않는다. 손을 떼면 틱당 +2씩 최대 100까지 회복한다
- [ ] **V-24 공중 하강과 비행 속도** 🟢
  - 준비: pmv01 탑승
  - 절차: 높은 곳에서 입력 없이 기다리고, 공중에서 W로 이동한다
  - 기대: 입력이 없으면 -0.18×0.98씩 하강한다. 공중 수평 속도는 0.2, 대시 중이면 0.4다
- [ ] **V-25 2블록 단차 오르기** 🟢
  - 준비: pmv01 탑승, 2블록 높이 계단
  - 절차: 단차 쪽으로 걸어간다
  - 기대: 점프 없이 2블록을 오른다(maxUpStep 2)
- [ ] **V-26 모드 전환(Y)** 🟡
  - 준비: pmv01 탑승
  - 절차: Y를 누른다
  - 기대: 메인과 서브 모드가 바뀐다. pmv01 모델에서 메인은 gun/pilebunker/vmissile/granadecanon 본, 서브는 hummer 본이 보인다(Pmv01EntityRenderer)
- [ ] **V-27 피격 연출(pmvc01 외)** 🟡
  - 준비: pmv01을 빈 상태로 둔다
  - 절차: 다른 플레이어나 화살로 기체를 공격한다
  - 기대: 클라이언트에서 SE_HIT와 피격 파티클이 나온다. 최대 체력은 200(BattleBalance.MECH_HEALTH)이다
- [ ] **V-28 애니메이션 컨트롤러와 부스터 화염** 🔴
  - 준비: pmv01, pmv02, pmv03 각각 탑승
  - 절차: 대기, 걷기, 점프, 회피, 공중 이동을 한다
  - 기대: animation.<mechName>.idle/walk/jump/evasion/dash/flylegs가 재생된다. 횡속도가 1을 넘으면 fire_rsb/lsb, 전진 속도가 1을 넘으면 fire_bpc*, 점프 중이면 fire_bp* 본이 보인다. pmv03은 pmv01 애니메이션 이름을 쓴다
- [ ] **V-29 기체 사운드 거리 감쇠** 🟡
  - 준비: pmv01 탑승자 1명과 관전자(멀티)
  - 절차: 관전자가 10블록, 60블록, 110블록 떨어진 곳에서 개틀링 소리를 듣는다
  - 기대: 거리에 따라 작아지다가 100블록을 넘으면 들리지 않는다

### PMV01 / PMV01B

- [ ] **V-30 개틀링(메인, 오른팔)** 🔴
  - 준비: pmv01 메인 모드, 10블록 앞에 husk
  - 절차: J(또는 우클릭)를 계속 누른다
  - 기대: 7틱 차지 후 BulletEntity를 연사한다(속도 0.9, 산포 2, 발당 기본 데미지 3. 발사 후 10틱 안에 맞으면 (10-경과틱)×3/20이 더해져 최대 4.5). SE_GATLING은 7틱마다 나고 키를 누르는 동안 이어진다
- [ ] **V-31 파일벙커(메인, 왼팔)** 🔴
  - 준비: pmv01 메인, husk 하드락(U) 상태
  - 절차: K(또는 좌클릭)
  - 기대: 록온 대상 쪽으로 돌진(지상 0.475×3)한 뒤 전방 AABB(6.5,3,18)~(-2,-3,-2)에 데미지 100, 넉백 2를 준다. SE_PILEBUNKER와 스파크 40개가 나온다. 쿨 20틱
- [ ] **V-32 그레네이드(메인, 왼어깨)** 🟡
  - 준비: pmv01 메인
  - 절차: O
  - 기대: GrenadeEntity를 발사한다(데미지 5, 폭발 4). 기체가 -3만큼 뒤로 밀리고 SE_GRENADE가 난다. 쿨 60틱
- [ ] **V-33 멀티락 수직 미사일(메인)** 🔴
  - 준비: pmv01 메인, husk 6마리 이상
  - 절차: P를 누른 채 적들을 조준하고 록온이 다 찰 때까지 둔다
  - 기대: 록온할 때마다 SE_TARGET이 나고(10틱 쿨) 최대 6개까지 잡힌다. 다 차면 MissileVerticalEntity 6발이 3틱 간격으로 대상에 나뉘어 날아간다(SE_MISSILE). P를 떼면 록온이 해제된다
- [ ] **V-34 해머(서브, 오른팔)** 🟡
  - 준비: pmv01 서브 모드, 돌 지형
  - 절차: J
  - 기대: 전방 5블록 지점에 반경 9/7/5 원기둥으로 블록이 아이템 드롭 없이 파괴된다(enablePlayerVehicleBlockDestruction=true). 기반암은 nonDestructiveBlocks라 남는다
- [ ] **V-35 스콥(서브, 왼팔)** 🟡
  - 준비: pmv01 서브 모드
  - 절차: K
  - 기대: 전방 8블록 아래쪽 지형을 파낸다. 쿨 20틱
- [ ] **V-36 PMV01B 동일 동작** 🟡
  - 준비: corestone_pmv01b로 소환
  - 절차: 위 PMV01 항목을 대충 반복한다
  - 기대: 모델(Pmv01bEntityModel)만 다르고 동작은 PMV01과 같다

### PMV02 (건설기)

- [ ] **V-37 니들(메인, 오른팔)** 🟡
  - 준비: pmv02 메인
  - 절차: 30블록 앞 블록을 바라보고 J
  - 기대: 시선 방향 40블록 레이캐스트로 맞은 블록 1개를 파괴한다
- [ ] **V-38 드릴(메인, 왼팔)** 🔴
  - 준비: pmv02 메인
  - 절차: 아래나 위를 바라보고 K를 계속 누른다
  - 기대: 20틱 차지 후 10틱마다 반경 5 구 범위를 파괴한다. 드릴 중에는 left_upper_arm 본이 시선 pitch를 따라간다(Pmv02EntityRenderer)
- [ ] **V-39 차지 해머 3단계(메인, 오른어깨)** 🟡
  - 준비: pmv02 메인, 평지
  - 절차: P를 5틱, 20틱, 40틱 이상 누르고 각각 뗀다
  - 기대: 떼거나 40틱이 되면 발사되고 fire 5틱째에 파괴한다. 차지가 10틱 미만이면 반경 5, 39틱 미만이면 10, 그 이상이면 15이고 원기둥 높이는 8이다
- [ ] **V-40 공중 해머** 🟡
  - 준비: pmv02 메인
  - 절차: 점프해서 공중에서 P를 누른 채 착지한다
  - 기대: 착지하면 구형 범위로 지형을 파괴한다
- [ ] **V-41 롤러(메인, 왼어깨)** 🟡
  - 준비: pmv02 메인, 언덕 지형
  - 절차: O를 누른 채 전진한다
  - 기대: 4틱마다 전방 5블록 지점의 7×16×7 범위를 파괴한다
- [ ] **V-42 블록 사출(서브, 오른팔)** 🔴
  - 준비: pmv02 서브, 주손에 돌 64개, 서바이벌
  - 절차: J
  - 기대: 돌이 BlockProjectileEntity로 날아가 설치된다. consumeBlocksWhenPlacing=true(기본)이면 1개씩 줄어든다
- [ ] **V-43 바큠(서브, 왼팔)** 🟡
  - 준비: pmv02 서브, 앞에 물/용암 웅덩이
  - 절차: K
  - 기대: 3×3 범위의 물/용암 소스 블록이 제거된다
- [ ] **V-44 블록 들기·던지기·떨어뜨리기(서브, 어깨)** 🟡
  - 준비: pmv02 서브, 주손에 블록 64개
  - 절차: P로 들고, 다시 P로 던진다. 다시 들고 O로 떨어뜨린다
  - 기대: 64개를 소비해 머리 위 6블록에 BlockMassEntity가 생긴다. 던지면 시선 방향 ×1.5로 날아가고, O를 누르면 (0,-1,0)으로 떨어진다
- [ ] **V-45 바닥 깔기(서브, 왼어깨)** 🟡
  - 준비: pmv02 서브, 주손에 블록
  - 절차: 들고 있는 블록 없이 O
  - 기대: 발밑 7×7 범위가 주손 블록으로 바뀐다
- [ ] **V-46 셜커박스 사용 금지** 🟢
  - 준비: pmv02 서브, 주손에 셜커박스
  - 절차: J, P, O를 눌러 본다
  - 기대: 사출/들기/깔기 모두 동작하지 않는다
- [ ] **V-47 dropItemsWhenDestroyBlock 설정** 🟡
  - 준비: config에서 dropItemsWhenDestroyBlock=true로 바꾸고 재시작
  - 절차: pmv02 니들/드릴로 흙을 파괴한다
  - 기대: true면 드롭이 생긴다(nonDropBlocks의 stone/grass/dirt/gravel은 제외). 기본값 false면 드롭이 없다

### PMV03 (대형)

- [ ] **V-48 탑승과 1인칭 메인 카메라** 🔴
  - 준비: `/give @s pomkotsmechs:corestone_pmv03`로 소환
  - 절차: 탑승하고 F5로 1인칭을 고른다
  - 기대: 카메라가 maincam 본 위치(×2 스케일)로 이동한다(CameraMixin). 크기 4×10, 승객 오프셋 5
- [ ] **V-49 콕핏 모델 렌더링** 🔴
  - 준비: pmv03 1인칭
  - 절차: 빈손일 때와 아이템을 들었을 때 화면을 본다
  - 기대: 1인칭 손/아이템 렌더 시점에 CockpitHudRenderer(GeoObjectRenderer)가 그려진다(PlayerRendererMixin, ItemRendererMixin). 마우스 pitch의 절반만큼 기울어진다
- [ ] **V-50 라이플(메인, 양팔)** 🟡
  - 준비: pmv03 메인, husk
  - 절차: J, K
  - 기대: BulletRifleEntity(데미지 50, 속도 3)가 나가고 SE_RIFLE이 난다. Action(20,6,8)이다. 서브 모드에서는 무기가 동작하지 않는다
- [ ] **V-51 멀티락 미사일** 🟡
  - 준비: pmv03 메인, 적 여러 마리
  - 절차: 양팔 키를 누른 채 조준해 록온을 채운다
  - 기대: MissileGenericEntity 6발(속도 1.4)이 록온 대상에 날아간다

### PMV03P (비행기/지상 겸용)

- [ ] **V-52 비행기 모드 비행** 🔴
  - 준비: /summon으로 pmv03p 소환 후 탑승(메인)
  - 절차: W/S/A/D, P(감속), O(가속)
  - 기대: 무중력으로 계속 전진한다. W/S는 피치 ∓2°, A/D는 요 ∓2°, 속도는 ±0.01씩 0.1~2 범위로 바뀐다. 에너지를 쓰지 않는다. 본체 pitch가 렌더러에 반영된다
- [ ] **V-53 비행기 무장** 🟡
  - 준비: pmv03p 메인, 적
  - 절차: J, K
  - 기대: J는 개틀링 2발(속도 2.5). K는 MissileEnemyEntity(MISSILE_HORIZONTAL, 데미지 8, 속도 1.4)이며 Action(60,2,18)이다
- [ ] **V-54 지상 모드, 2인 좌석, 부력** 🟡
  - 준비: pmv03p, 플레이어 2명
  - 절차: Y로 서브 모드로 바꿔 주행하고, 물 위로 들어가 본다
  - 기대: 서브 모드는 일반 지상 이동이고 prop/tire 애니메이션이 나온다. seat1/seat2에 각각 앉는다. 물에서 뜬다

### PMVT01 (탑승형 터렛)

- [ ] **V-55 터렛 사격과 HUD** 🔴
  - 준비: /summon으로 pmvt01 소환 후 탑승
  - 절차: J를 계속 누른다
  - 기대: 좌우 총구에서 번갈아 BulletGrenadeEntity(데미지 40, 폭발 2, 무중력, 속도 3)를 쏘고 small_canon 키프레임에서 SE_SHOTGUN이 난다. HUD는 커스텀 십자선과 체력 바만 보인다
- [ ] **V-56 터렛 고정 성질** 🟢
  - 준비: pmvt01 탑승
  - 절차: WASD와 L을 누르고, 근처에서 TNT를 터뜨린다
  - 기대: 이동하지 않는다. 넉백 저항 1이고 폭발을 무시한다. L(회피) 자리에 무기가 덮어써져 있다(기준선)

### PMVC01 커스텀 기체: 기본

- [ ] **V-57 탑승 불가 조건 메시지** 🟡
  - 준비: Rusty 기체 2대: 하나는 IsLocked, 하나는 고장 상태(아래 고장 항목 참고)
  - 절차: 각각 우클릭하고, Shift+우클릭도 해 본다
  - 기대: 잠긴 기체는 pmvc01.locked, 고장난 기체는 pmvc01.broken 메시지가 나오고 타지 않는다. Shift+우클릭은 FAIL이다. 탑승하면 달리기가 풀린다
- [ ] **V-58 첫 탑승 발전과제** 🔴
  - 준비: 새 월드, Rusty 기체
  - 절차: 탑승한다
  - 기대: 파츠와 연료가 갖춰져 있으면 발전과제 pomkots_mechs/ride_the_mech가 달성된다
- [ ] **V-59 작동 조건(파츠와 연료)** 🟡
  - 준비: corestone_pmvc01로 소환한 빈 기체, 연료를 뺀 Rusty 기체
  - 절차: 탑승해서 WASD와 무기 키를 누른다
  - 기대: 머리, 몸통, 팔, 다리, 제너레이터와 연료 중 하나라도 없으면 움직이지도 쏘지도 않는다(canWork:938)
- [ ] **V-60 연료 소모와 연료 바** 🟡
  - 준비: Rusty 기체, 서바이벌, pellet 1개만
  - 절차: 탑승한 채 계속 움직인다
  - 기대: 펠릿 1개로 workSecPerFuel×40틱 동안 움직이고 HUD 연료 바가 줄어든다. 바 너비가 40 미만이면 빨간색이다. 크리에이티브는 소모하지 않는다
- [ ] **V-61 기체 메뉴 키(I)** 🔴
  - 준비: Rusty 기체 탑승. 데이터패드(pomkots_datapad)가 있을 때와 없을 때
  - 절차: I(mech_menu)를 누른다. 내려서 도보 상태에서도 눌러 본다
  - 기대: 데이터패드가 없으면 MechWorkbenchMenu가 VIEW 모드로 열리고, 있으면 DataPadMenu가 열린다. 화면, 슬롯, 이름 바꾸기가 깨지지 않는다. 도보 중에는 아무 화면도 열리지 않는다. E(기본 인벤토리 키)는 탑승 중 오른어깨 무기로만 동작한다
- [ ] **V-62 워크벤치에서 파츠 교체** 🔴
  - 준비: `/give @s pomkotsmechs:mechworkbench_block_item`, 아무도 타지 않은 Rusty 기체
  - 절차: 워크벤치로 기체 메뉴를 ASSEMBLE 모드로 열고 EXT1(슬롯 10)에 hoverunit을 넣는다
  - 기대: 승객이 없으면 ASSEMBLE 모드로 열린다. 넣은 뒤 기체 외형(spine 부착점)에 바로 반영된다
- [ ] **V-63 적재율과 속도** 🟢
  - 준비: 가벼운 프리셋과 무거운 프리셋(무기와 탄창 가득)
  - 절차: 같은 거리를 걸어서 시간을 잰다
  - 기대: 적재 비율이 0.5를 넘으면 1-0.4×(r-0.5)로 느려지고, 1을 넘으면 약 0.2/(1+e⁴) 수준으로 거의 못 움직인다
- [ ] **V-64 걷기, 대시, 점프** 🟡
  - 준비: Rusty 기체
  - 절차: W 걷기, 회피 후 이동, B 점프
  - 기대: 걷기 0.5×spd, 대시 1.5×spd, 점프 1.5×jump modifier이고, 호버 중이면 별도 배수가 붙는다(Pmvc01:1835-1858)
- [ ] **V-65 회피(지상/공중/부스터 없음)** 🔴
  - 준비: Rusty 기체, 부스터를 뺀 기체
  - 절차: 각 방향으로 L을 지상과 공중에서 누른다
  - 기대: 지상은 0.475×12×spd×evasionMod, 공중은 ×7, 호버 중은 ×10×0.8이다. Action(15,0,15)이다. 부스터가 없으면 지상에서만 회피하고 evasion_front/back/left/right 애니메이션이 나온다
- [ ] **V-66 에너지 고갈과 오버히트** 🟡
  - 준비: Rusty 기체
  - 절차: 에너지가 0이 될 때까지 공중 상승과 회피를 반복한다
  - 기대: 에너지가 0이 되면 60틱 오버히트가 걸린다. HUD 에너지 바는 빨간 배경과 빨간 바가 되고 그동안 회피와 상승을 쓸 수 없다. 글라이딩 중에는 충전되지 않는다
- [ ] **V-67 벽점프** 🟡
  - 준비: Rusty 기체, 높은 벽
  - 절차: 벽에 붙어 공중에서 B를 누르고, L과 동시에도 눌러 본다
  - 기대: Action(9,6,4)이다. 차지 중에는 y=0으로 매달리고, 발동하면 +2로 튀어 오른다(회피와 동시면 회피×2, +1.5). 스파크와 흙 파티클이 나온다
- [ ] **V-68 리페어킷 수리** 🟡
  - 준비: Rusty 기체(REPAIR_KIT 슬롯 17에 repairkit), `/damage`로 체력을 깎는다
  - 절차: 쉼표를 눌렀다 뗀다(H는 누르지 않음)
  - 기대: 킷 1개를 써서 체력 +100(RepairKitItem.HEAL_AMOUNT)을 회복한다. HAPPY_VILLAGER 30개와 PLAYER_LEVELUP 소리가 나고 HUD 수리킷 숫자가 1 줄어든다
- [ ] **V-69 피격 강도별 연출** 🟡
  - 준비: Rusty 기체 탑승, 3인칭
  - 절차: `/damage`로 10, 30, 80을 각각 준다
  - 기대: 데미지 15 이하는 normal, 15 초과는 middle, 50 초과는 heavy 연출이다. 스파크 5/10/15개, 사운드 쿨 10틱, HUD 흔들림 min(dmg×0.5, 10)이 적용된다(ClientHudShake, Pmvc01:566)
- [ ] **V-70 고장 상태와 복구** 🔴
  - 준비: Rusty 기체 탑승
  - 절차: 남은 체력보다 큰 `/damage`를 준 뒤 다시 공격하고, 리페어킷이나 워크벤치로 최대 체력까지 회복시킨다
  - 기대: 체력 1에 고장 상태가 되고 강제로 하차한다. deactivate 애니메이션, SE_EXPLOSION, 파괴 파티클이 나온다. 고장 중에는 데미지를 받지 않는다(/kill과 void 제외). 최대 체력이 되면 복구되고 inactivate 애니메이션이 나온다(Pmvc01.hurt:5175-5213)
- [ ] **V-71 기체 사망과 내용물 드롭** 🔴
  - 준비: Rusty 기체
  - 절차: `/kill @e[type=pomkotsmechs:pmvc01]`
  - 기대: deathTime 10에서 ExplosionEntity 연출이 나오고, DISCARDED가 아니므로 파츠와 인벤토리가 땅에 떨어진다
- [ ] **V-72 물속과 무인 상태** 🟢
  - 준비: Rusty 기체
  - 절차: 물속에서 오래 버티고, 무인 기체 옆에서 TNT를 터뜨린다
  - 기대: 산소가 줄지 않는다. 운전자가 없으면 폭발 피해를 받지 않는다
- [ ] **V-73 저장/재접속 유지** 🔴
  - 준비: Rusty 기체: 색 변경, 탄약 일부 사용, 연료 일부 소모, 잠금 상태, 비행 모드 중
  - 절차: 월드를 저장하고 다시 들어오고, 청크를 멀리 벗어났다가 돌아온다
  - 기대: TextureColor, FuelNow, IsBroken, IsLocked, ArmWeaponRackDeployedSides, BulletNum1~4가 유지된다. 비행 상태는 NORMAL로 돌아온다. 청크 언로드 때 PomkotsMechsSaveData.updateMech가 호출된다
- [ ] **V-74 탑승 시 3인칭 강제** 🟡
  - 준비: 1인칭 상태, forceThirdPersonViewWhenRidingMech=true(기본)
  - 절차: Rusty 기체에 타고 내린다
  - 기대: 타면 3인칭 후방 시점이 되고, 내리면 원래 시점으로 돌아온다. 설정이 false면 바뀌지 않는다(MechCameraHandler)
- [ ] **V-75 1인칭 카메라와 콕핏(전신 커버 머리)** 🔴
  - 준비: 전신 커버(isFullCovered) 머리 파츠를 단 기체와 일반 머리 기체
  - 절차: 탑승 후 F5로 1인칭을 고르고 걷는다
  - 기대: 전신 커버 머리는 eyecam 본 위치 카메라와 콕핏 모델이 보인다. 일반 머리는 maincam 위치 카메라이고 콕핏이 없다
- [ ] **V-76 파츠와 무기 렌더링** 🔴
  - 준비: Rusty 기체, 다른 프리셋
  - 절차: 3인칭으로 360° 둘러보고 회피와 사격을 한다
  - 기대: 머리/몸/팔/다리 파츠, 손/팔/어깨 무기, spine(hover), backpack(SB/builder/glider) 확장이 본을 따라 움직인다. 색상 텍스처가 적용되고 어깨 무기가 없으면 hanger 본이 숨는다. 이름표는 표시되지 않는다
- [ ] **V-77 사운드 키프레임과 루프 사운드** 🔴
  - 준비: Rusty 기체
  - 절차: 걷기, 착지, 리로드, 대시, 수직 상승을 한다
  - 기대: se_step, se_gashan, se_machine, se_reload(탄창 파티클 포함) 같은 GeckoLib 사운드 키프레임이 재생된다. 대시 루프(0.6)와 부스트 루프(수직 0.6, SB 0.8, 비행 0.7)가 이어졌다가 멈춘다

### PMVC01 커스텀 기체: 무기

- [ ] **V-78 ONE_SHOT 무기(예: 라이플)** 🟡
  - 준비: Motion RIFLE 무기를 단 기체
  - 절차: 무기 키를 누른다
  - 기대: maxTick 10, 2틱째에 1발을 쏜다. 해당 무기의 right_hand/left_hand 같은 애니메이션 컨트롤러가 재생된다
- [ ] **V-79 CONTINUOUS 무기(개틀링/SMG/어깨 기관총)** 🟡
  - 준비: GATLING_GUN 계열 무기
  - 절차: 키를 누르고 있다가 뗀다
  - 기대: 4틱째부터 2틱 간격으로 계속 쏘고, 떼면 리셋된다. kasumi(SPIN_UP_GATLING_GUN)는 30틱째부터 4틱에 3발
- [ ] **V-80 CHARGE 무기(해머/Kutara 레이저)** 🟡
  - 준비: `/give @s pomkotsmechs:kutara`를 워크벤치로 장착
  - 절차: 짧게(<40틱) 누르고 떼고, 길게(≥40틱) 누르고 뗀다
  - 기대: 떼면 fireStart+5에 발사한다. Kutara는 40틱 이상이면 지속빔(sustain 91)이고 그 동안 이동 잠금과 반동 0.06이 있다. 사용 중 HUD 쿨다운은 끝까지 비어 있다
- [ ] **V-81 MULTI_LOCK 미사일과 링크 발사** 🔴
  - 준비: 양 어깨에 같은 미사일 무기, 적 여러 마리
  - 절차: 어깨 키를 누른 채 조준해 록온을 채우고 뗀다. 양쪽을 동시에도 해 본다
  - 기대: 키를 뗄 때 록온 수만큼 발사한다(MULTI_MISSILE은 2,4,6,8,10,12틱). 같은 미사일 무기가 양쪽에 있으면 링크 발사한다
- [ ] **V-82 TOGGLE 무기(RAISE_THROW)** 🟡
  - 준비: RAISE_THROW 무기
  - 절차: 키를 한 번 누르고 다시 누른다
  - 기대: 한 번에 들고 다음 입력에 던진다(maxTick 9, 4틱째). left_hand와 다른 컨트롤러의 토글 판정 차이가 있으니 좌우 양쪽을 확인한다
- [ ] **V-83 빈 슬롯 기본 펀치와 근접 무기** 🟡
  - 준비: 팔 무기를 뺀 기체, SABER/TOMAHAWK/YARI 무기
  - 절차: 빈 손 키, 근접 무기 키를 누른다
  - 기대: 빈 손은 PUNCH: 데미지 20, 넉백 2, 쿨 100, 범위 AABB(4.5,4,10)~(-2,-4,-4), SE_PILEBUNKER. 근접 무기는 지정 틱(TOMAHAWK 10, CIRCLE_BLADE 7 등)에 타격한다
- [ ] **V-84 탄 소진 자동 리로드와 HUD 탄수** 🟡
  - 준비: Rusty 기체, 서바이벌
  - 절차: 한 무기를 탄이 떨어질 때까지 쏜다
  - 기대: HUD 탄수 바가 줄다가 0이 되면 빨간 배경이 되고 60틱 자동 리로드가 시작된다(빨간 진행 바). 탄창 수가 1 줄고, 0이 되면 숫자가 빨간색이다. 미사일 계열은 바로 다음 탄창으로 넘어간다
- [ ] **V-85 수동 리로드(H+무기 키)** 🟡
  - 준비: 탄을 일부 쓴 무기
  - 절차: H를 누른 채 해당 무기 키를 누른다
  - 기대: 60틱 리로드가 시작되고 그동안 해당 무기는 리셋되어 쏘지 않는다. se_reload 키프레임과 탄창 파티클이 나온다
- [ ] **V-86 탄창 64개 표시(기준선 버그)** 🟢
  - 준비: 탄창 64개를 넣은 무기
  - 절차: HUD 탄창 숫자를 본다
  - 기대: 1.20.1에서는 magazineNum이 6비트라 0으로 보인다(Pmvc01:4001). 업그레이드 후에도 같은 값인지 기록한다
- [ ] **V-87 어깨 무기 랙 교체** 🔴
  - 준비: ARM_WEAPON_RACK 특성 파츠와 손·어깨 무기
  - 절차: 어깨 키를 누른다
  - 기대: ArmWeaponSwapAction(0,10,10)으로 10틱째에 손과 어깨 무기, 탄약이 바뀐다. w_arm_weapon_swap_* 애니메이션과 se_weapon_swap이 나오고 렌더러는 어깨 보관 변환을 쓴다
- [ ] **V-88 동시 사용 불가 무기 제약** 🟢
  - 준비: PUNCH/SABER/LARGE_MISSILE 같은 비동시 무기 2개
  - 절차: 두 키를 동시에 누른다
  - 기대: 한쪽이 동작 중이면 다른 쪽이 시작되지 않는다
- [ ] **V-89 HUD 거리 표시 색상** 🔴
  - 준비: Rusty 기체, husk를 5/30/100블록에 배치
  - 절차: 각 대상을 소프트락/하드락하고 오른팔 키를 누른 채 본다
  - 기대: 십자선 오른쪽에 "%.1fm"가 뜨고, 무기 사거리에 따라 OPTIMAL은 녹색, EFFECTIVE는 노랑, MAXIMUM/OUT은 빨강이다. 블록을 볼 때는 항상 녹색이고, 150블록 밖은 "-- m"이다

### 록온·스캔·윙맨 (client/input)

- [ ] **V-90 소프트락** 🔴
  - 준비: circuitsoftlock 장착 기체(Rusty), husk
  - 절차: 조준선 ±10° 안에 husk를 두고 무기 키를 누른다. 그 다음 30° 밖으로 시선을 돌린다
  - 기대: target_soft 마커가 뜨고 lock soft 패킷이 서버로 간다. 30°를 벗어나면 해제된다
- [ ] **V-91 하드락과 카메라 자동 추적** 🔴
  - 준비: circuithardlock 장착 기체, 움직이는 몹
  - 절차: U를 누르고 마우스를 움직여 보고, U를 다시 누른다
  - 기대: 대상 선택 순서는 소프트락 대상 → 조준선 → 50블록 안 가장 정면이다. target_hard 마커가 뜨고 카메라가 대상을 자동으로 따라간다(TurnToLockonTarget mixin). 다시 누르면 해제된다
- [ ] **V-92 멀티락 마커** 🔴
  - 준비: 미사일 무기, 적 여러 마리
  - 절차: 미사일 키를 누른 채 적을 훑는다
  - 기대: 10틱마다 1개씩 target_multi 마커와 SE_TARGET이 생긴다. 키를 떼면 unlockTargetMulti가 전송된다
- [ ] **V-93 스캔** 🔴
  - 준비: 하드락 회로가 없는 기체(Rusty)
  - 절차: H 없이 U를 누른다
  - 기대: ACT_SCAN(100,2,20)으로 개인 스캔이 퍼지고 주변 엔티티에 발광 하이라이트가 생긴다(EntityScanHighlightMixin). 내가 탄 기체는 하이라이트되지 않는다
- [ ] **V-94 록온 대상 필터와 시야 차단** 🟡
  - 준비: config targetLockPlayers/targetLockPomkotsVehicles/targetLockNonPomkotsMobs, 벽 뒤 몹
  - 절차: 각 설정을 false로 바꾸고 록온을 시도하고, 벽 뒤 몹도 조준한다
  - 기대: false인 종류는 록온되지 않는다. 블록에 가린 대상도 록온되지 않는다. 사거리는 150(비행 중 300), 시야각 10°다
- [ ] **V-95 구형 기체 록온** 🟡
  - 준비: pmv01, husk
  - 절차: J(weak), U(strong), P(multi)를 각각 눌러 본다
  - 기대: 오른팔은 소프트, U는 하드, P는 멀티락으로 동작한다. P를 떼면 멀티락이 해제된다
- [ ] **V-96 윙맨 명령** 🟡
  - 준비: 내 윙맨이 할당된 상태(다른 영역), 소프트락 대상
  - 절차: H+쉼표를 누르고 떼고, H+U를 눌러 본다(소프트락 있을 때/없을 때)
  - 기대: 150블록 안의 윙맨이 regroup하고 액션바에 wingman.regroup이 뜬다. 공격 명령은 wingman.attack, 대상이 없으면 wingman.no_soft_lock, 범위 안에 윙맨이 없으면 wingman.none이다

### PMVC01 확장 유닛

- [ ] **V-97 슈퍼부스트(SB 유닛)** 🟡
  - 준비: Rusty 기체(protosbunit 장착)
  - 절차: EXT 키(N/M)를 누르고, 비행 중 다시 누른다
  - 기대: Action(60,14,6)이다. 차지 중 SPIRAL 파티클이 나오고, 이후 시선 방향 속도 4로 돌진하며 매 틱 에너지를 쓴다. 다시 누르면 해제되고 대시가 유지된다. 호버 상태였다면 복원된다
- [ ] **V-98 호버 유닛** 🟡
  - 준비: hoverunit 장착
  - 절차: EXT를 눌러 켜고 물 위를 이동한 뒤 다시 누른다
  - 기대: 지면/물/용암 위 높이 3을 유지한다(10블록 안 대상). 수면 위에서 WATER_WAKE 물보라가 나온다. 다시 누르면 꺼진다
- [ ] **V-99 글라이더 유닛** 🟡
  - 준비: gliderunit 장착, 높은 곳
  - 절차: 공중에서 EXT를 누른다
  - 기대: 하강 속도 -0.2를 목표로 천천히 내려오고, 착지하면 종료된다. 글라이딩 중에는 에너지가 충전되지 않는다
- [ ] **V-100 레일 슬라이더** 🟡
  - 준비: railslider 장착, 레일과 파워드 레일, 곡선 레일 코스
  - 절차: 레일 위에서 EXT를 눌러 바인드하고 주행한 뒤 다시 EXT를 누른다
  - 기대: 바인드되면 bindrail 애니메이션이 나온다. 마찰 0.02, 파워드 레일은 가속(최대 20), 꺼진 파워드 레일은 감속한다. 속도가 2를 넘으면 다리 스파크가 나온다. 레일이 끝나거나 다시 누르면 해제된다. 곡선에서의 속도는 기준선과 비교한다
- [ ] **V-101 빌더 유닛** 🔴
  - 준비: builderunit 장착, 핫바에 블록
  - 절차: EXT로 빌드 모드에 들어가고, 오른팔 키를 뗄 때 배치, 오른어깨를 떼서 회전, 왼어깨를 떼서 패턴 변경을 한다
  - 기대: 20블록 앞에 BlockPlacementPreviewEntity 미리보기가 따라오고 핫바가 보인다. ACT_PLACE_BLOCK(21,15,5)로 배치되고 회전은 90° 단위다
- [ ] **V-102 코어드릴 합체** 🟡
  - 준비: coredrill 장착, 근처에 Pmb99(다른 영역)
  - 절차: EXT를 누르고, 다시 누른다
  - 기대: ACT_GATTAI(60,5,60)로 Pmb99에 합체하고 좌석이 Pmb99의 seatPos만큼 옮겨진다. 합체 중 멀티락 수는 제한이 없다. 다시 누르면 내린다

### PMVC01 비행 유닛

- [ ] **V-103 비행 모드 진입 조건** 🟡
  - 준비: `/give @s pomkotsmechs:flightunit`을 EXT1에 장착
  - 절차: 지상에서 EXT, 공중 저속에서 EXT, 공중 고속(수평 ≥0.30)에서 EXT를 누른다
  - 기대: 지상이나 저속에서는 액션바에 flight.requires_airborne이 나온다. 조건이 맞으면 10틱 변형(5틱째 적용) 후 FLIGHT가 된다. 속도 ≥4.5면 플립을 생략한다. flight_wing/booster 본이 보인다
- [ ] **V-104 기본 비행 조작(SUPER_BOOST_STYLE)** 🔴
  - 준비: flightControlType="SUPER_BOOST_STYLE"(기본), 비행 중
  - 절차: 마우스를 크게 빠르게 휘둘러 선회한다(SUPER_BOOST_STYLE에서는 A/D가 비행 이동에 쓰이지 않는다)
  - 기대: 시선 방향으로 2.8블록/틱 비행한다. 회전은 yaw 100°/s, pitch 80°/s로 제한된다(EntityFlightTurnMixin, FlightClientController). 선회 뱅크는 마우스 yaw 변화량×3으로 정해지는 표시용 기울기이며 최대 ±35°다(회피 중에는 0)
- [ ] **V-105 자유 비행 조작(SIMPLE_FLIGHT_SIM)** 🔴
  - 준비: config flightControlType="SIMPLE_FLIGHT_SIM"으로 재시작, 멀티 서버
  - 절차: 비행 중 마우스로 pitch/yaw를 조작하고 A/D로 롤하고, 3인칭을 본다
  - 기대: 클라이언트는 틱당 최대 35°(롤 2.8°/틱)로 쿼터니언을 돌리고 flight_orientation 패킷을 서버로 보낸다. 다만 travel()이 매 틱 조종사 yaw/pitch로 자세를 다시 계산해 덮어쓰므로, 롤이 유지되는지와 다른 플레이어에게 같은 자세로 보이는지는 1.20.1에서 먼저 실측해 기록한다. 3인칭 카메라는 기체 뒤 14, 위 4 블록에서 자세를 따라간다(CameraMixin)
- [ ] **V-106 비행 슈퍼부스트** 🔴
  - 준비: 비행 모드 + SB 유닛
  - 절차: SB의 EXT를 누르고, 다시 누른다
  - 기대: 14틱 워밍업 후 속도가 2배가 된다. 화면 FOV가 최대 +11 넓어지고(FlightFovMixin) 기체가 진동한다. 다시 누르면 해제된다. 에너지가 없거나 오버히트면 시작하지 않는다
- [ ] **V-107 비행 회피** 🟡
  - 준비: 비행 중
  - 절차: A/D+L, W+L, S+L, 입력 없이 L을 누른다
  - 기대: 롤 ±1, 위 2, 아래 -2, 가속 3 방향으로 각각 +2.70 회피한다. 클라이언트는 flightEvasionDirection(2/-2/-1/1/3)을 kpm 패킷으로 보낸다. 상하 회피 중에는 스피드 라인이 흐려진다
- [ ] **V-108 GERWALK 변형** 🟡
  - 준비: 비행 중
  - 절차: H를 누른 채 EXT를 누르고, B+W/B+S를 누르고, 다시 H+EXT를 누른다
  - 기대: FLIGHT와 GERWALK가 바뀐다. GERWALK에서는 무중력이고 상하 회피 ±1.1, 수평 회피는 일반 방식이다. gerwalk_evasion 컨트롤러가 재생된다
- [ ] **V-109 비행 강제 해제** 🟡
  - 준비: 비행 중
  - 절차: 벽에 박고, 물에 들어가고, Shift로 내리고, 고장 상태로 만든다
  - 기대: 충돌하면 속도 ×0.15 후 NORMAL이 된다. 물, 하차, 고장, 유닛 제거 때도 NORMAL로 돌아온다
- [ ] **V-110 비행 중 무기 제한과 록온 거리** 🟡
  - 준비: 비행 중, 비행 불가 무기
  - 절차: 해당 무기 키를 누르고, 200블록 밖 적을 록온한다
  - 기대: 비행 불가 무기는 액션바에 flight.weapon_blocked가 나오고 쏘지 않는다. 비행 중 록온 거리는 300이다
- [ ] **V-111 비행 시각 효과(스피드 라인, 날개 트레일)** 🔴
  - 준비: 비행 중 3인칭과 1인칭
  - 절차: 평상 비행, 슈퍼부스트, 착지 후를 비교한다
  - 기대: HUD에 방사형 스피드 라인 72개가 그려진다(FlightSpeedEffects, Tesselator 직접 그리기). 날개 끝 4개 본에서 9틱 수명의 리본 트레일이 나온다(Pmvc01FlightTrailRenderer, 180블록 안). 비행이 끝나면 서서히 사라진다

### HUD (PomkotsHud)

- [ ] **V-112 구형 기체 HUD** 🔴
  - 준비: pmv01 탑승
  - 절차: 무기를 쏘고 에너지를 쓰고 피격당한다
  - 기대: 중앙에 32px crosshair0(알파 0.6), 하단에 체력 바 120×3, 십자선 아래에 에너지 바 25×2, 십자선 좌우에 쿨다운 바 4개(2×8)가 보이고 값에 따라 줄었다 늘어난다
- [ ] **V-113 PMVC01 HUD** 🔴
  - 준비: Rusty 기체
  - 절차: 각 무기를 쏘고 리로드하고 연료와 에너지를 쓴다
  - 기대: 64px 커스텀 십자선, 무기별 쿨다운(2×12), 탄수 바, 탄창 숫자, 체력/연료 바(120×3), 에너지 바(35×2), 수리킷 아이콘과 숫자가 보인다. 핫바가 보일 때는 위치가 20px 위로 올라간다
- [ ] **V-114 체력 경고 문구** 🟡
  - 준비: Rusty 기체
  - 절차: `/damage`로 체력을 40%와 30% 이하로 만든다
  - 기대: 40% 이하는 노란 "WARNING: ARMOR LOW", 30% 이하는 빨간 "DANGER: ARMOR LOW"가 깜빡인다(속도 0.15/0.4)
- [ ] **V-115 다른 기체 머리 위 체력 바** 🔴
  - 준비: 탑승하지 않은 pmv01과 Rusty 기체, enableHudHealthBar=true
  - 절차: 기체를 바라보고 피해를 주고, 직접 타 본다
  - 기대: 머리 위에 거리에 따라 크기가 바뀌는 체력 바가 그려진다(RenderUtils.renderAdditionalHud/2). 내가 탄 기체와 F1 상태에서는 그려지지 않는다
- [ ] **V-116 화면 흔들림(미션 연출 패킷)** 🔴
  - 준비: 미션 효과 패킷이 shake를 포함해 발생하는 상황(미션 영역)
  - 절차: 1인칭과 3인칭에서 각각 겪는다
  - 기대: 1인칭은 ClientScreenShake로 카메라 위치와 회전이 흔들린다(CameraMixin, 최대 강도 20). 3인칭은 ClientHudShake로 HUD만 흔들린다

### 입력·네트워크·서버

- [ ] **V-117 키 설정 화면과 리바인드** 🔴
  - 준비: —
  - 절차: 옵션 > 조작에서 "Pomkots-Bots" 카테고리를 찾아 weapon_arm_r(기본 우클릭)을 다른 키로 바꾸고 탑승해 쏜다
  - 기대: 13개 항목이 보인다(mech_menu, evasion~repair. 이름은 언어 파일 번역으로 표시). 바꾼 키로 발사되고, 바뀐 키 설정은 재시작 후에도 유지된다
- [ ] **V-118 바닐라 키 병행 입력** 🔴
  - 준비: pmv01 탑승
  - 절차: Space, Ctrl, 마우스 좌/우클릭으로 점프, 회피, 무기를 써 본다
  - 기대: 전용 키와 똑같이 동작한다. 입력이 바뀔 때만 kpm 패킷(short 비트 + byte)이 전송된다
- [ ] **V-119 멀티플레이 입력 동기화** 🔴
  - 준비: 데디케이티드 서버, 플레이어 2명
  - 절차: A가 pmvc01/pmv01을 조종하고 B가 지켜본다
  - 기대: B 화면에서 A 기체의 이동, 애니메이션, 부스터 화염, 무기 발사가 보인다. pmvc01은 조준 pitch(map 패킷, 3틱마다 0.5° 이상 변할 때)가 반영돼 팔과 무기 방향이 맞는다
- [ ] **V-120 데디케이티드 서버 기동과 기체 사용** 🔴
  - 준비: Fabric 데디케이티드 서버(Forge는 범위 제외). 1.20.1 기준선에서는 fabric.mod.json `depends`에 `leawind_third_person`이 환경 구분 없이 있으므로 서버에도 설치한다(fabric.mod.json:38).
  - 절차: 서버를 띄우고 접속해서 기체를 소환하고 탑승하고 쏜다
  - 기대: 서버가 클라이언트 전용 클래스 로딩(Minecraft/LocalPlayer, 공용 mixins 목록의 CameraAccessor) 때문에 크래시하지 않는다. 록온 패킷 처리 중 동시성 예외가 없다

### 기준선 메모 (V)
- 1.20.1 버그·특이점(업그레이드 후 같은 동작인지 비교할 기준. 고치면 "의도된 변경"으로 기록)
  - PomkotsVehicleBase.java:613: `IS_BOOST`가 `SynchedEntityData.defineId(Pmvc01Entity.class, …)`로 다른 클래스에 정의돼 있다. 데이터 ID 검증이 엄격해지면 크래시할 수 있다.
  - ActionWeapon.java:79: `isOnFire() && motion==PUNCH || motion==SABER`의 연산자 우선순위 때문에 SABER는 동작 중 매 틱 슈퍼부스트를 해제한다.
  - Pmvc01Entity.java:2283 useEnergy: 에너지가 부족해도 0으로 만들고 오버히트 60틱을 건 뒤 true를 반환한다. 그 행동 1회는 허용된다.
  - Pmvc01Entity.java:3996-4012 AmmoManager.serialize: magazineNum이 6비트(0x3F)라 64개가 0으로 보인다. reloadTicks도 6비트(최대 63)지만 RELOAD_TICKS가 60이라 지금은 문제없다.
  - TargetLocker.java:462: `isLockingSoft()`가 `targetHard != null`을 반환한다.
  - PomkotsMechs.java:1894-1964: ls/uls/lh/ulh/lm/lmc/ulm C2S 핸들러가 context.queue 없이 네트워크 스레드에서 엔티티를 직접 다룬다.
  - RailBindComponent.java:415-428: 곡선 레일의 방향 벡터가 정규화되지 않아 곡선 구간 속도가 비정상일 수 있다.
  - Pmvc01 애니메이션: left_hand 컨트롤러는 isToggleOn, 나머지는 isToggleOnStart를 써서 TOGGLE 무기 애니메이션의 좌우 타이밍이 다르다.
  - Pmv02Entity.java:71-72: ACT_LIFT_BLOCK과 ACT_THROW가 둘 다 R_SHL_SUB 타입으로 등록돼 HUD 쿨다운에는 하나만 반영된다.
  - Pmvt01Entity.registerActions: super를 부르지 않아 키 0(EVASION)에 무기가 등록된다. 애니메이션 이름은 "animation.pmt01.*"이다.
  - mechName: Pmv03은 "pmv01", Pmv03p는 "pmv02"로 애니메이션을 재사용한다. turret01은 적 Pmt01을 소환한다. corestone_pmb01은 기능이 없다.
  - Pmvc01Entity.java:179: MOVEMENT_DIAGNOSTICS=true지만 호출부는 주석 처리돼 있다. entity/vehicle/custom/rail/proto/*는 데드코드다.
  - PlacementPreviewEntityManager: 호출부가 모두 주석이다(PomkotsMechsClient.java:674-686). 빌더는 BlockPlacementPreviewEntity를 쓴다.
  - 쓰이지 않는 코드: PomkotsHud.java:896-982의 renderHealthBar 오버로드 2개(LOGGER.info 포함). LivingEntityRendererMixin.onRender의 본문은 주석이다.
  - Pmvc01EntityRenderer.getMainCameraPosition: x/z는 스케일하지 않고 y에만 DEFAULT_SCALE을 곱한다.
  - FlightControlType은 실제로 쓰인다(FlightClientController, CameraMixin). 기본값은 SUPER_BOOST_STYLE이다.
- 주요 수치:
  - 구형 기체 HP 200, 에너지 최대 100(+2/틱), 수직 부스트 5/틱
  - 리로드 60틱, 리페어킷 +100
  - 록온 거리 150(비행 300), 시야각 10°, 구형 멀티락 최대 6
  - 비행 순항 2.8, 최소 1.15
- 설정 기본값(PomkotsConfig.java:10-27):
  - enablePlayerVehicleBlockDestruction=true, enableHudHealthBar=true
  - consumeBlocksWhenPlacing=true, dropItemsWhenDestroyBlock=false
  - forceThirdPersonViewWhenRidingMech=true, targetLock*=true
  - flightControlType="SUPER_BOOST_STYLE"
- 공용 엔티티 코드(PomkotsVehicleBase, Pmvc01Entity)가 Minecraft, LocalPlayer, ClientHudShake를 직접 참조한다(Pmvc01:566 등).
- 공용 mixins 목록에 클라이언트 클래스 대상인 CameraAccessor가 들어 있다(pomkotsmechs.mixins.json).
- 탑승한 플레이어는 LivingEntityMixin.hurt로 어떤 데미지도 받지 않는다. 의도된 동작이므로 유지할지 확인이 필요하다.

### 업그레이드 고위험 포인트 (V)
- **탑승 입력**: `pilot.xxa/zza`(PomkotsVehicleBase.travel:306-307), `player.input.up/down/left/right`(UserInteractionManager), `isSecondaryUseActive`에 의존한다. Input 레코드와 탈것 제어 흐름(tickRidden/getRiddenInput) 변경으로 깨질 가능성이 가장 높다. → V-20, V-21, V-52, V-104, V-107
- **KeyMapping**: 카테고리 문자열 "Pomkots-Bots"가 KeyMapping.Category 체계로 바뀐다. consumeClick 기반 U/Y 처리와 Architectury KeyMappingRegistry 호환성을 확인해야 한다. → V-117, V-118, V-26
- **네트워킹**: FriendlyByteBuf 기반 C2S(kpm, map, flight_orientation, 록온 7종)를 CustomPacketPayload와 StreamCodec으로 다시 써야 한다. 록온 핸들러의 context.queue 누락도 이때 정리한다. → V-119, V-105, V-90, V-92, V-120
- **Mixin 시그니처**: defaultRequire=1이라 하나만 실패해도 기동하지 않는다.
  - TurnToLockonTarget: MouseHandler.turnPlayer의 지역 변수 8개를 LocalCapture.CAPTURE_FAILHARD로 잡는다. 거의 확실히 깨진다.
  - GuiMixin: renderHotbar 등 7개 메서드가 Gui 레이어 체계로 바뀐다.
  - CameraMixin.setup, FlightFovMixin.getFov(반환형), EntityFlightTurnMixin.turn
  - ItemRendererMixin.render(BakedModel 인자), PlayerRendererMixin.renderRightHand
  - BotDriverRenderer(LivingEntityRenderer.render → RenderState), MultiPlayerGameModeMixin
  - → V-91, V-17, V-16, V-15, V-49, V-106
- **hurt 시그니처**: LivingEntityMixin.hurt(탑승자 무적), PomkotsVehicleBase/Pmvc01.hurt(고장 판정, 피격 연출)는 hurtServer(ServerLevel, …) 분리에 맞춰야 한다. → V-14, V-70, V-69, V-27
- **GeckoLib 4→5 렌더링**:
  - actuallyRender, preApplyRenderLayers, renderRecursively, renderFinal, GeoRenderLayer.renderForBone, GeoObjectRenderer(콕핏)
  - 이 위에서 좌석 위치(getRenderedSeatBoneOffset), 카메라 본, 부스터 본 표시, 파츠와 무기 부착, 비행 트레일이 모두 계산된다.
  - SerializableDataTicket과 SoundKeyframe 핸들러도 바뀐다.
  - → V-28, V-76, V-75, V-77, V-111
- **저수준 렌더 API**:
  - FlightSpeedEffects와 RenderUtils의 RenderSystem.setShader, Tesselator.getBuilder, BufferBuilder.endVertex, graphics.flush
  - RenderType.create(NO_DEPTH_TRIANGLES), RenderType.debugQuads
  - 대부분 없어지거나 바뀐다.
  - → V-111, V-115
- **GuiGraphics/HUD**: blit 시그니처(RenderType 함수 인자), RenderSystem.setShaderColor 제거, ClientGuiEvent.RenderHud의 float tickDelta→DeltaTracker. → V-112, V-113, V-114, V-89, V-55
- **아이템 NBT**:
  - getOrCreateTag(코어스톤 used 플래그, 캡슐 프리셋·저장 데이터, PrimaryColor)는 Data Components로 옮겨야 한다.
  - ColorHandlerRegistry tint는 아이템 모델 tint 소스로 바뀐다.
  - 기존 월드의 캡슐과 코어스톤이 제대로 변환되는지 확인해야 한다.
  - → V-01, V-07, V-08, V-09, V-05
- **Menu/Screen**: HasCustomInventoryScreen + MenuProvider(MechWorkbenchMenu, DataPadMenu), unpackLootTable. → V-61, V-62
- **엔티티 데이터와 저장**:
  - SynchedEntityData 정의 클래스 불일치(IS_BOOST)
  - addAdditionalSaveData/readAdditionalSaveData(ValueInput/ValueOutput 전환)
  - PomkotsMechsSaveData(SavedData 등록 방식)
  - → V-73, V-21
- **속성/물리**: setMaxUpStep은 STEP_HEIGHT 속성으로 바뀌고, AttributesMixin(<clinit>에서 MAX_HEALTH 상한 수정)은 Holder 등록 방식 변경의 영향을 받는다. → V-25, V-63
- **데디케이티드 서버 안전성**: 공용 mixins 목록의 CameraAccessor, 공용 엔티티 안의 클라이언트 클래스 참조. → V-120
