# 26.3 이식 결과 (2026-12-16)

`upgrade/26.3` 브랜치에서 1.20.1 코드를 MC 26.3 / Fabric / GeckoLib 5.5.7로 옮긴 결과입니다. 원칙은 "동작 1:1 이식, 버그 수정은 별도 커밋"입니다. 코드에서 동작이 달라진 곳은 모두 `PORT-NOTE(26.3)` 주석으로 표시했습니다(약 315곳, `rg -n "PORT-NOTE" src`). 남은 `PORT-TODO`는 없습니다.

## 자동 검증 결과

| 항목 | 결과 |
|---|---|
| `./gradlew build` (JDK 25) | 성공. `build/libs/pomkotsmechs-fabric-0.0.1-alpha.8+26.3.jar` |
| 전용 서버 기동 | 성공. 믹스인·레지스트리·데이터팩 오류 없음 |
| 엔티티 전체 소환 (RCON) | 102종 모두 소환 성공, 예외 없음 |
| 아이템 전체 생성 | 245종 모두 `/summon item`으로 생성 성공 |
| 블록 전체 설치 | 25종 모두 `/setblock` 성공 |
| 저장 후 재시작 | 엔티티 NBT 저장·로드 정상. 직렬화 경고 0건 |
| 게임룰 | `/gamerule pomkotsmechs:map_edit_mode true/false` 동작 |
| 클라이언트 (Xvfb + Mesa) | 월드 접속, GeckoLib 엔티티(보스·메크·소형 몹) 렌더링, 핫바 아이템 아이콘(GeckoLib 아이템, 틴트 스폰 에그, circuit select 모델), 탑승 1인칭 콕핏 HUD, 3인칭 확인. 애니메이션 bake 오류 0건 |

전용 서버 검증 중 찾아 고친 것(별도 `fix(26.3)` 커밋):
- `CameraAccessor`(클라이언트 전용 대상)가 common 믹스인에 있어 전용 서버가 뜨지 않음. 1.20.1에도 같은 설정이 있었음.
- synched data가 배열 방식이 되면서 `MechTraderEntity`가 `GenericPomkotsMonster.class`로 정의한 id 때문에 몬스터 전체가 소환 시 크래시. 투사체 하위 클래스가 부모의 예측 id를 정의하지 않아 크래시.
- 애니메이션 JSON의 `"vector": ["linear", ...]`(GL4는 0으로 처리)를 GL5가 거부해 애니메이션 45개 실패. 0으로 치환.
- `circuit_mobility` 모델 UV가 텍스처 범위 밖이라 circuit 아이템 모델이 통째로 실패.

## 26.3에서 바뀌는 사용자 관점 사항

- 게임룰 ID: `pomkotsmechsMapEditMode` → `pomkotsmechs:map_edit_mode`.
- 아이템 NBT 명령: `/give @s pomkotsmechs:x{...}` → `/give @s pomkotsmechs:x[minecraft:custom_data={...}]`.
- SavedData 파일명: `pomkotsmechssavedata` 등 소문자 ID 유지(새 월드 전용 결정에 따라 1.20.1 월드 이전은 지원하지 않음).
- 엘리베이터·게이트·레이더 좌표는 int 배열로 저장된다(구 월드 호환 없음).
- 스폰 에그: 26.3에 틴트 템플릿이 없어 1.20.1 템플릿 텍스처를 모드에 넣고 상수 틴트로 같은 색을 낸다.
- Leawind Third Person 연동은 제거(결정 사항).

## 동작이 달라졌거나 확인이 필요한 부분 (수동 테스트 때 우선 볼 것)

| 영역 | 내용 | 관련 케이스 |
|---|---|---|
| 피격 처리 | `hurt`가 `hurtServer`/`hurtClient`로 나뉨. 클라이언트 측 피격 이펙트는 `hurtOrSimulate` 경로로 유지 | 전투 전반 |
| 블록 내부 판정 | `checkInsideBlocks` 오버라이드 불가 → `isAffectedByBlocks()=false`. 보스·Pmvc01·엘리베이터류에서 stepOn/불 처리도 건너뜀 | 보스, 엘리베이터 |
| 컬링 | `Entity.noCulling` 삭제 → `PomkotsNoCulling` 인터페이스 + 렌더러 `affectedByCulling` | 원거리 렌더링 |
| 탑승 위치 | `positionRider` 오버라이드로 1.20.1 오프셋 재현 | 탑승 전반 |
| 레이드 스폰 데이터 | 다른 몹에 SNBT를 적용할 때 `/data merge`처럼 병합(없는 키는 기본값으로 초기화하지 않음) | 레이드 |
| Pmvc01 파츠 렌더링 | 파츠 레이어를 GeckoLib 5 per-bone 렌더 태스크로 재작성. 비행 유닛 텍스처는 별도 패스 | 커스텀 메크 외형 전체 |
| GUI 3D 미리보기 | 워크벤치 파츠/아이템 미리보기를 picture-in-picture 렌더러로 재작성. 위치·크기·조명 육안 확인 필요 | 워크벤치 |
| 라디오 초상화 | 조명이 바닐라 `ENTITY_IN_UI`로 고정 | 라디오 |
| 콕핏 HUD | 시점 회전 역행렬로 포즈 재구성 | 1인칭 탑승 |
| 휘두르기 취소 | `LivingEntity.swing` 취소가 패킷까지 막는지 미확인 | 탑승 중 공격 |
| 사운드 | 개발 환경에 `se_beam2_loop`, `se_panel_open/close` 파일이 없음(Modrinth jar에도 없음, 1.20.1과 동일) | 사운드 |

엔티티 이름 번역 키가 없는 것(예: `entity.pomkotsmechs.pmt01`)은 1.20.1에도 없던 것이라 그대로 두었습니다.

## 이식 후 전수 검증 (2026-12-16)

1.20.1 원본과 대조하는 다중 에이전트 검증(코드 24구간 + 에셋/데이터/등록/네트워크·저장/믹스인·플랫폼/렌더링)을 돌려
34건 중 29건(중복 합쳐 18가지)이 실제 문제로 확인되었고 모두 수정했다 (커밋 c4e2e06..be86e7f).

| 영역 | 문제 | 확인 |
|---|---|---|
| 탑승 이동 | 26.3은 ServerPlayer.xxa/zza를 채우지 않아 WASD 지상 이동 불가 | 클라이언트 접속 후 pmv01 탑승, W 3초에 약 26블록 전진, D로 우측 이동 |
| 루트테이블 | 옛 functions/conditions 키 무시 → 개수·점수 조건·custom_data 미적용 | /loot insert 결과 재료 4개, 월드 로그 조각 custom_data 확인 |
| 보스 HP | AttributesMixin이 max_health가 아닌 air_drag_modifier 상한을 수정 | pmb06 max_health 7144 |
| 무적 시간 | setInvulnerableTime이 26.3에선 완전 무적 → Earthbreak/Earthraise 무피해 등 | Earthbreak 소환 시 좀비 사망 |
| 피격 연출 | 클라이언트 hurt() 미호출로 피격음/스파크/HUD 흔들림 없음 | 수동 확인 필요 |
| 용암/물 | Pmvc01·보스가 용암 피해·소화 처리를 받지 않음 | 수동 확인 필요 |
| 블록 좌표 NBT | 게이트/엘리베이터 {X,Y,Z} 오프셋이 0이 됨 | setblock 후 data get으로 확인 |
| 기타 | 클라이언트 시선 스냅, 클로너 쿨다운, 캡슐 위치, 근접 사거리, 샐비저 청크 티켓, 아레나 프로필 탭, 탑승 중 팔 휘두름/창 찌르기, 큰 아이템 아이콘 잘림, 글로우마스크 | 아이콘은 핫바 스크린샷으로 확인, 나머지 수동 확인 필요 |
| 원본 버그 | 커스텀 스포너 0 나누기 크래시, ArenaMatchData UUID 로드 | 스포너 배치 후 크래시 없음 |
