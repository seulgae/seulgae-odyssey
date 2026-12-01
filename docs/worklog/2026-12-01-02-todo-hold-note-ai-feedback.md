# 2026-12-01 #02 — 할 일 보류(사유)·완료 내용·AI 피드백

## 요청
- 해야 할 일에 **보류** 상태를 추가하고, "뭐랑 같이 해야 해서 보류" 같은 **사유**를 적는다. 탭: 진행 중 / 보류 / (오늘 완료) / 완료 / 전체
- 완료한 일에 **완료 내용**을 적는 칸
- 그 내용을 토대로 **AI 피드백**을 받는다 (ChatGPT·Gemini·Claude 어디서나 쓰는 프롬프트 방식, 문제집 채점과 같은 흐름)

## 설계
| 항목 | 결정 |
|---|---|
| 보류 | 진행 중인 할 일만 보류할 수 있고 사유 필수(500자). 보류 해제하면 사유도 지움. **완료하면 보류는 자동으로 풀림** |
| 완료 내용 | 완료한 할 일에만 적음(2000자). 비우면 삭제. 완료를 취소해도 내용은 남김 |
| AI 피드백 | 오늘(한국 시간, 완료 처리한 날) 완료한 일 + 지금 보류 중인 일로 프롬프트를 만든다. 결과 `{"feedbacks": [{"todoId", "feedback"}]}` 를 할 일마다 저장 |
| 화면 | 상태 탭에 "보류", 목록에 보류 칩·사유, 상세에서 보류/해제·완료 내용·AI 피드백, 머리말에 "AI 피드백" 버튼 |

## 만든 것
| 영역 | 내용 |
|---|---|
| DB (Flyway V18) | `tb_odsy_todo` 에 `held`, `hold_reason`, `held_at`, `completion_note`, `ai_feedback`, `ai_feedback_at` |
| 엔티티 | `Todo.hold / releaseHold / writeCompletionNote / saveAiFeedback`, `changeCompleted` 가 완료 시 보류 해제 |
| API | `PATCH /todos/{id}/hold`, `PUT /todos/{id}/completion-note`, `GET /todos/feedback-prompt`, `POST /todos/feedback` |
| 서비스 | `TodoFeedbackService`(+impl), 프롬프트 `prompts/todo-feedback.md` |
| 프론트 | `TodoDetailDialog`(보류·완료 내용·피드백), `TodoFeedbackDialog`(신규), `TodoItem` 보류 칩, `TodosPage` 보류 탭·AI 피드백 버튼 |

## 배운 점
- **상태 규칙은 엔티티에 둔다**: "완료한 일은 보류할 수 없다", "완료하면 보류가 풀린다" 를 `Todo` 메서드 안에 넣어서,
  어느 경로(목록 체크박스, AI 붙여넣기 가져오기 등)로 완료해도 같은 규칙이 지켜진다.
- **"오늘" 의 기준 시간대**: 서버가 UTC 로 돌아도 `completedAt.atZoneSameInstant(Asia/Seoul).toLocalDate()` 로 한국 날짜를 구해 비교한다.
- **컨트롤러 슬라이스 테스트의 함정**: `@WebMvcTest` 인 `SecurityConfigTest` 는 컨트롤러가 의존하는 빈을 `@MockitoBean` 으로 다 넣어 줘야 뜬다.
  컨트롤러에 `TodoFeedbackService` 를 추가하자 컨텍스트 로딩이 실패해서 가짜 빈을 추가했다.

## 확인 (실제로 실행한 것)
- 새 DB 테스트 6개: 사유 없는 보류 400·완료 시 보류 해제·완료한 일 보류 400, 보류 해제 시 사유 삭제·남의 할 일 404, 완료 내용은 완료한 일만·2000자 초과 400·비우면 삭제,
  프롬프트에 오늘 완료(완료 내용)·보류(사유)만 포함·진행 중 제외·오늘 날짜·"ChatGPT" 없음, 돌아볼 일이 없으면 빈 프롬프트, 피드백 저장·남의 todoId 400
- 전체: 단위 테스트 65개, DB 테스트 108개(개발 DB), javadoc 통과
- 프론트 lint·build 통과
- **아직 안 한 것**: 로그인한 브라우저에서 보류·완료 내용·피드백 붙여넣기를 직접 해 보기, 실제 AI 응답 형식 확인
