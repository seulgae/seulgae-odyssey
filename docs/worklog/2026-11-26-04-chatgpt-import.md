# 2026-11-26 #04 — ChatGPT 답변 붙여넣기 → DB 저장 구조

## 작업 요약
- ChatGPT에 미리 학습시켜 둘 **지시문(프롬프트)**을 만들었다.
  - 위치: `backend/src/main/resources/prompts/chatgpt-import-prompt.md`
  - 앱 안의 "ChatGPT 프롬프트 보기"에서 복사할 수 있다.
- ChatGPT 답변을 붙여넣으면 아래 순서로 처리된다.
  1. JSON 추출
  2. 값 검증·정형화
  3. **미리보기**: 테이블별로 신규 / 수정 / 변경 없음을 보여준다.
  4. **저장**: 전부 성공하거나 전부 취소된다.
- 할 일, 학습, 지원 현황은 기존처럼 각자의 테이블에 저장된다.
- 붙여넣은 원문은 새 테이블 `tb_odsy_import_history`에 따로 보관한다(Flyway V2).

## 전체 흐름
```
[ChatGPT 프로젝트 지침에 프롬프트 1회 등록]
        ↓ "JPA 35강까지 들었어, 오디세이랩 서류 붙었어"
[ChatGPT] → ```json { "version":1, "todos":[], "studies":[...], "jobApplications":[...] } ```
        ↓ 복사 → 앱 헤더 "ChatGPT 붙여넣기"
POST /api/v1/imports/preview  → 저장 없이 정형화 결과 (ImportPreviewDTO)
        ↓ 확인
POST /api/v1/imports          → 한 트랜잭션으로 tb_odsy_todo / study / job_application 반영
                                 + tb_odsy_import_history 에 원문 기록
        ↓
화면: DATA_CHANGED 이벤트 → 대시보드·목록 자동 새로고침
```

## 핵심 결정과 이유
| 결정 | 이유 |
|---|---|
| **수동 복사·붙여넣기** (OpenAI API 연동 안 함) | API 키와 비용이 들지 않는다. 대화는 익숙한 ChatGPT 앱에서 하고, 앱은 결과만 받는다. |
| **미리보기 → 저장 2단계** | AI 결과는 틀릴 수 있다. 무엇이 어느 테이블에 들어가고 무엇이 바뀌는지 사람이 확인한 뒤 저장한다. |
| **저장할 때 서버가 다시 계산** | 미리보기 응답을 그대로 믿지 않는다. 그 사이 데이터가 바뀌었거나 요청이 조작됐어도 안전하다. |
| **기존 항목이면 수정(upsert)** | "35강까지 들었어"를 붙여넣을 때마다 학습이 하나씩 새로 생기면 안 된다. 같은 항목 기준은 아래 표와 같다. |
| **null 값은 "언급 없음"** | ChatGPT는 바뀐 값만 보내므로, 보내지 않은 값은 기존 값을 그대로 둔다. |
| **하나라도 오류가 있으면 전부 취소** | 일부만 저장되면 무엇이 들어갔는지 헷갈린다. 오류는 "할 일 #2: dueDate ..."처럼 위치를 정확히 알려준다. |
| **너그러운 해석** | 코드 블록·앞뒤 문장, 끝 쉼표·주석, 모르는 필드, 한글 코드("면접", "긴급")를 받아준다. ChatGPT 답변의 흔한 흔들림을 흡수하기 위해서다. |
| **원문 보관** (`raw_text`) | 나중에 "이 데이터가 왜 이렇게 바뀌었지?"를 추적할 수 있다. |

### 같은 항목 판단 기준 (공백·대소문자 무시)
| 종류 | 기준 |
|---|---|
| 할 일 | 같은 title 의 **미완료** 할 일 (완료된 같은 이름은 새로 만든다) |
| 학습 | 같은 title |
| 지원 현황 | 같은 companyName (+ positionTitle 이 있으면 같은 포지션). 같은 회사가 여러 건인데 포지션이 없으면 오류로 알린다. |

## 백엔드 구성 (`ingest` 도메인)
```
ingest/
  controller/ImportController        GET /prompt, POST /preview, POST /
  dto/     ImportPayloadDTO, *ImportItemDTO, ImportPreviewDTO, ImportRowDTO, ImportChangeDTO, ImportResultDTO
  entity/  ImportHistory              (tb_odsy_import_history)
  repository/ImportHistoryRepository
  service/ ImportService
  service/impl/ImportServiceImpl      계획(plan) → 미리보기 / 실행
               ImportPayloadParser    JSON 추출·해석 (Jackson 3, 너그러운 설정)
               ImportValues           값 검증·코드 변환, 오류 누적
```
- 패키지 이름이 `import`가 아닌 이유: `import`는 Java 예약어라서 패키지 이름으로 쓸 수 없다.
- **plan 패턴**: 각 항목을 "미리보기 행 + 저장 시 실행할 동작(Runnable)"으로 만든다.
  - 미리보기는 행만 돌려준다.
  - 저장은 같은 계획을 다시 만든 뒤 동작을 실행한다.

## 실행한 명령과 결과
```
gradlew test     → 16 tests, 0 failures  (붙여넣기 해석 테스트 5개 추가)
gradlew dbTest   → 11 tests, 0 failures  (ImportFlowDbTest 3개 추가, V2 마이그레이션 적용)
npm run lint / build → 통과
```
- dbTest 첫 시도는 `odyssey_dev_app` 비밀번호 오타로 실패했다(`password authentication failed`). 다시 입력해서 통과했다.

## 브라우저 확인
1. 빈 계정에 붙여넣었다. 결과는 신규 4(할 일 2, 학습 1, 지원 1)였고, 저장 직후 대시보드가 자동으로 갱신됐다.
2. 두 번째 대화 내용을 붙여넣었다.
   - 수정 3: 할 일 미완료→완료, 학습 진도 7→9, 지원 단계 면접→최종 합격("최종 합격" 한글 인식)
   - 신규 1: 하버테크
3. `"11월 25일"` 같은 잘못된 날짜를 넣으면 오류 1건이 표시되고 저장 버튼이 비활성화된다.
   - 이때 버튼 문구가 "저장할 내용 없음"으로 나와 헷갈렸다. "오류 n건 수정 필요"로 고쳤다.
4. 모바일(375px)에서는 미리보기가 전체 화면으로 열린다. "긴급"은 중요로 인식되고, 같은 진도는 "변경 없음"으로 흐리게 표시된다.

## 개념 복습
| 개념 | 한 줄 정리 |
|---|---|
| Upsert | 있으면 수정(update), 없으면 추가(insert). 여기서는 DB 기능이 아니라 서비스 코드에서 "같은 항목" 기준으로 판단한다. |
| 트랜잭션 원자성 | 여러 테이블에 쓰는 작업을 하나로 묶어, 중간에 실패하면 모두 되돌린다(all-or-nothing). |
| 더티 체킹 | JPA가 조회한 엔티티 값을 바꾸면 커밋할 때 UPDATE SQL이 자동으로 나간다. 수정 항목은 `save()` 호출 없이 반영된다. |
| 방어적 파싱 | 외부(AI·사용자) 입력은 형식이 흔들린다는 전제로, 너그럽게 읽되 검증은 엄격하게 한다. |

## 사용 방법 (사용자)
1. 앱 헤더 **ChatGPT 붙여넣기** → **ChatGPT 프롬프트 보기** → **프롬프트 복사**
2. ChatGPT에서 프로젝트를 만들고 지침에 붙여넣는다(또는 GPTs 지침).
3. 그 프로젝트 대화에서 자유롭게 말하고, 받은 답변을 통째로 앱에 붙여넣어 미리보기 → 저장한다.

## 남은 일
- CI/CD는 내일 진행한다.
- 개발 DB 테스트 계정 `ui_check`, `ui_check2` 정리 여부를 결정해야 한다.
- 붙여넣기 이력을 보는 화면은 아직 없다(DB에만 저장됨). 필요하면 추가한다.
