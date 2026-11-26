# 2026-11-27 #01 — 모바일 세로 배치 · 체크박스 · 항목별 ChatGPT 입력

## 요청과 변경
| 요청 | 처음 해석 → 다시 고친 것 |
|---|---|
| 요약 카드를 모바일에서 한 줄로 | 처음에는 "한 줄 = 가로 슬라이드(•••)"로 이해해서 슬라이더를 만들었다. 실제 의도는 **세로로 한 줄씩 쌓아 아래로 내리며 보기**였다. 슬라이더를 지우고 모바일 1열·sm 이상 3열로 바꿨다. 카드 안을 한 줄(아이콘 \| 숫자·제목)로 배치해 높이를 낮춘 것은 그대로 두었다. |
| 다가오는 할 일 체크박스 | 32px로 키우고 오른쪽 끝으로 옮겼다. 할 일 목록 페이지도 같은 컴포넌트를 쓰므로 함께 바뀌었다. |
| 상단바 ChatGPT 붙여넣기를 항목별로 | 헤더 버튼을 없앴다. 할 일·학습·지원 현황의 **추가 팝업 안**에 「직접 입력 \| ChatGPT로 입력」 탭을 넣었다. 프롬프트도 화면별로 3개로 나눴다. |

> 배운 점: "한 줄"처럼 해석이 갈리는 말은 구현 전에 그림(텍스트 스케치)으로 한 번 확인하는 편이 빠르다.

## ChatGPT 입력 구조 (화면별)
```
할 일 추가 팝업 ─ [직접 입력 | ChatGPT로 입력]
                              ① 할 일 전용 프롬프트 복사 (내용 보기 가능)
                              ② 답변 붙여넣기 → 미리보기 → 저장
GET  /api/v1/imports/prompt?target=TODO
POST /api/v1/imports/preview?target=TODO
POST /api/v1/imports?target=TODO
```
| target | 프롬프트 파일 | JSON 키 | 저장 테이블 |
|---|---|---|---|
| TODO | `prompts/todo.md` | `todos` | `tb_odsy_todo` |
| STUDY | `prompts/study.md` | `studies` | `tb_odsy_study` |
| JOB_APPLICATION | `prompts/job-application.md` | `jobApplications` | `tb_odsy_job_application` |

- 각 프롬프트는 자기 항목만 다룬다. 다른 항목은 넣지 말라고 지시하고, 예시도 그 항목 것만 둔다.
- 다른 항목이 섞여 들어오면 오류로 알리고 아무것도 저장하지 않는다.
  - 예: 할 일 화면에 `studies`가 들어오면 "이 화면에서는 할 일만 등록할 수 있습니다. studies 1건은 학습 진도 화면에서 붙여넣어 주세요."
- 해당 키가 비어 있으면 "○○ 전용 프롬프트로 받은 답변인지 확인해 주세요"라고 알린다.
- 이력 테이블에 어느 화면에서 붙여넣었는지 남긴다. Flyway V3에서 `tb_odsy_import_history.target` 컬럼과 CHECK 제약을 추가했다.
  - V2 시절의 기존 행에는 화면 정보가 없어서 NULL을 허용했다.
- 수정 팝업(기존 항목 편집)에는 ChatGPT 탭을 띄우지 않는다. 새로 추가할 때만 보인다.

## 실행한 명령과 결과
```
gradlew test     → 16 tests, 0 failures
gradlew dbTest   → 13 tests, 0 failures  (ImportFlowDbTest 5개: 화면별 프롬프트, 이력 target,
                                         두 번째 붙여넣기=수정, 다른 항목 섞임 거부, 오류 시 전체 취소)
npm run lint / build → 통과
```
- 백엔드 재시작은 비밀번호를 다시 입력하지 않고 `restart.flag` 파일로 처리했다.
  - 실행 스크립트가 플래그를 감지하면 bootRun을 끝내고 dbTest와 bootRun을 다시 실행한다.
  - 비밀번호는 그 PowerShell 창의 메모리에만 있다.

## 브라우저 확인 (모바일 375px)
- 대시보드 요약 카드 3개가 세로로 쌓이고, 헤더에 붙여넣기 버튼이 없어졌다.
- 학습 추가(+) → ChatGPT로 입력 탭 → 학습 전용 프롬프트 내용 보기 → 답변 붙여넣기 → 미리보기 순서로 확인했다.
  - 수정: 토비의 스프링 9 → 12
  - 신규: 정보처리기사 실기
- 2건을 저장하자 목록이 바로 갱신됐다(70%, 15%).
- 할 일·지원 현황 프롬프트는 각자 전용 문구로 내려온다. 잘못된 target을 보내면 400이 돌아온다.

## 개념 복습
| 개념 | 한 줄 정리 |
|---|---|
| `@RequestParam` + enum | 쿼리 문자열 `?target=STUDY`를 enum으로 바로 받는다. 없는 값이면 Spring이 400으로 거절한다. |
| 컬럼 추가 마이그레이션 | 이미 적용된 V2 파일은 고치지 않고, 새 버전 V3로 `ALTER TABLE`을 한다. Flyway는 적용된 파일이 바뀌면 checksum 오류를 낸다. |
| 반응형 grid | `gridTemplateColumns: { xs: '1fr', sm: 'repeat(3, 1fr)' }`로 화면 폭에 따라 1열과 3열을 바꾼다. |
