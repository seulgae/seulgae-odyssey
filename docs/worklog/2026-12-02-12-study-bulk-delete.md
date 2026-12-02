# 2026-12-02 #12 — 학습 진도 선택 삭제·전체 선택 (문제집은 구독 취소), 구독 취소 시 데이터 삭제 점검

## 요청
1. 학습 진도에도 전체 선택 → 구독 취소(삭제)를 만든다.
2. 구독을 취소하면 저장된 데이터가 일괄 삭제되는지 확인한다.

## 2. 점검 결과 — 이미 일괄 삭제된다
구독 취소(`BookSubscriptionServiceImpl.unsubscribe`)와 학습 하나 삭제(`StudyServiceImpl.delete` → `unsubscribeByStudy`)는 한 트랜잭션에서 이렇게 지운다.

| 데이터 | 지우는 방법 |
|---|---|
| 내 답안·채점 점수·채점 피드백 (`tb_odsy_book_answer`) | `answerRepository.deleteByMemberIdAndBookId` |
| 내 메모·받은 설명 (`tb_odsy_book_memo`) | `memoRepository.deleteByMemberIdAndBookId` |
| 내 오답 노트·AI 보완 (`tb_odsy_book_wrong_note`) | `wrongNoteRepository.deleteByMemberIdAndBookId` (#07 에서 추가) |
| 구독 (`tb_odsy_book_subscription`) | 삭제 |
| 연결된 학습 진도 (`tb_odsy_study`) | 삭제 |
| 문제집 자체 | 공개 문제집은 남김(다른 사람도 씀). **숨김 문제집이고 남은 구독자가 없으면** 문제집도 삭제(챕터·문제는 FK CASCADE) |

- 책을 참조하는 표를 마이그레이션에서 모두 찾아(`REFERENCES tb_odsy_book`) 빠진 것이 없는지 확인했다: chapter·question(책 소속), subscription·memo·wrong_note(회원 데이터, 위에서 삭제), answer(문제 경유, 위에서 삭제).
- 이번에 이것을 테스트로 고정했다(`StudyBulkDeleteDbTest`).

## 1. 학습 진도 선택 삭제
| 영역 | 변경 |
|---|---|
| API | `POST /api/v1/studies/bulk-delete {ids}` → `{deletedCount, unsubscribedCount}`. 문제집 학습은 구독 취소, 일반 학습은 삭제, 남의 ID 는 무시. 한 트랜잭션 |
| 화면 | "선택 삭제" → 카드마다 체크박스(카드를 눌러도 선택), 막대에 "n개 선택됨 · 문제집은 구독 취소", **전체 선택(전체 개수, 모든 페이지)**·해제·취소·삭제 |
| 확인창 | 문제집이 섞여 있으면 "문제집 n개는 구독 취소되어 답안·채점 결과·메모·오답 노트가 모두 삭제됩니다" 를 따로 알린다 |

## 배운 점
- "지워지나?" 를 확인할 때는 코드만 읽지 말고 **그 대상을 참조하는 표를 스키마에서 모두 찾아** 하나씩 대조한다. 새 표(오답 노트)를 만들 때 구독 취소 경로에 넣었던 것처럼, 표가 늘 때마다 이 목록을 갱신해야 한다.
- 전체 선택은 "지금 페이지" 가 아니라 "전체" 인지 명확히 보여 준다 (`전체 선택 (12)`).

## 확인
- 새 DB 테스트 `StudyBulkDeleteDbTest`: 일반 1 + 문제집 1 + 남의 1 → 2개 삭제·1개 구독 취소, 내 구독·답안·메모·오답 노트 0, 남의 학습·공개 문제집은 남음, 빈 목록 400
- 전체: 단위 74개, DB 120개(개발 DB), javadoc 통과 / 프론트 lint·build 통과
- **아직 안 한 것**: 로그인한 화면에서 직접 선택 삭제해 보기
