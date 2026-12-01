# 2026-12-01 #03 — 기존 사용 금액에 사용한 날짜 기록

## 요청
- 계획 달성 보상의 "기존 사용 금액"은 입력할 수 있지만 **언제** 썼는지 남지 않는다.
  날짜를 기록하고, **이달 사용 기록에 빨간색으로** 함께 보여 달라.

## 분석
- 기존 사용 금액은 `tb_odsy_food_budget` 에 **월당 한 행(합계)** 으로 덮어쓰기 저장된다. 날짜 칸이 없었다.
- 이달 사용 기록(`entries`)은 보상 결제(`tb_odsy_reward_spend`)만 보여 줬다.

## 한 일
| 영역 | 변경 |
|---|---|
| DB (Flyway V19) | `tb_odsy_food_budget.spent_on DATE` 추가 (예전 행은 NULL) |
| API `PUT /rewards/food-budget` | `spentOn` 을 받음. 비우면 이번 달은 오늘, 지난 달은 그 달 마지막 날. 다른 달·미래 날짜는 400 |
| API `GET /rewards` | `previousSpendOn` 추가. `entries` 에 `kind`(`SPEND`/`PREVIOUS`)를 붙이고, 기존 사용 금액이 있으면 `PREVIOUS` 한 줄을 날짜순으로 섞음 |
| 화면 `FoodRewardCard` | 기존 사용 금액 입력에 "사용한 날" 날짜 칸, 사용 기록에서 `PREVIOUS` 는 빨간색 "· 기존 사용" (날짜 없으면 "날짜 미기록") |

## 배운 점
- **합계 한 줄을 기록처럼 보여 주기**: 저장 구조(월 합계 1행)는 그대로 두고, 조회할 때 목록에 한 줄을 끼워 넣었다.
  예산 계산(`previousSpend + spent`)이 바뀌지 않아 기존 동작을 깨지 않는다.
- **NULL 이 섞인 정렬**: 예전 행은 날짜가 없으므로 `Comparator.nullsLast(reverseOrder())` 로 최근 날짜가 위, 날짜 없는 줄은 맨 아래.
- **날짜 검증은 서버에서도**: 화면의 `min`/`max` 는 안내일 뿐이라 서버가 "그 달 안, 오늘 이전" 을 다시 확인한다.

## 확인
- 새 DB 테스트 `previousSpendKeepsDateAndAppearsInEntries`: 날짜 저장·목록에 PREVIOUS 로 표시, 미래·다른 달 400, 날짜 생략 시 오늘, 0원이면 목록에서 빠짐
- 전체: 단위 65개, DB 109개(개발 DB), javadoc 통과 / 프론트 lint·build 통과
- **아직 안 한 것**: 로그인한 브라우저에서 빨간색 표시 직접 확인
