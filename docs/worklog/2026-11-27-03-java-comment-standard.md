# 2026-11-27 #03 — 백엔드 Java 주석 표준화 (Javadoc)

## 작업 요약
- 사용자가 준 블로그 글("좋은 주석 작성법")의 규칙을 백엔드 Java 파일 77개(main + test)에 적용했다.
- **코드는 한 줄도 바꾸지 않았다.**
  - 주석과 빈 줄을 뺀 "코드만" 비교해서 77개 파일 모두 같음을 확인했다.
- `build.gradle`에 UTF-8 인코딩과 javadoc 설정을 추가했다.
  - `gradlew javadoc`으로 HTML API 문서(`build/docs/javadoc/index.html`)를 만들 수 있다.

## 적용한 규칙 (블로그 → 이 프로젝트)
| 블로그 규칙 | 적용 방식 |
|---|---|
| 클래스 설명 주석: import 다음, `/** */`, 기능·용도 + `@author` `@version` `@see` | 모든 클래스·인터페이스·레코드·enum 위에 설명 + `@author seulgae` / `@version 1.x, 작업 내용` / `@see` |
| 멤버 함수 설명 주석: 기능 한두 줄 + 파라미터(타입·이름) + 리턴 + 예외 | public 메서드에 `@param 이름 (타입) 설명` / `@return` / `@exception` |
| public function 위주로 단다. 과도한 주석은 가독성을 떨어뜨린다. | 서비스 인터페이스, 컨트롤러, 엔티티의 도메인 메서드, `from()`, 리포지토리 조회 메서드에만 단다. getter, DI 생성자, `@Override` 구현 메서드에는 달지 않는다(인터페이스 문서를 상속). |
| 구현 주석 `/* */`, `//` (block 주석은 첫 줄 비움) | private 메서드·내부 타입의 문서 주석을 구현 주석으로 바꿨다. 한 줄이면 `//`, 여러 줄이면 `/*` 단독 줄로 시작한다. |
| 짧은 주석은 `//` | 코드 안 설명은 그대로 `//`로 둔다. |

### 블로그와 다르게 한 부분 (javadoc 도구 때문)
| 블로그 | 바꾼 형태 | 이유 |
|---|---|---|
| `@param int a 설명` | `@param a (int) 설명` | javadoc은 `@param` 바로 뒤를 **파라미터 이름**으로 읽는다. `int`가 이름으로 잡혀 오류가 난다. |
| `@see None` | `@see 관련클래스` 또는 `@see "tb_odsy_todo"` | `@see`에는 실제 참조나 따옴표 문자열만 올 수 있다. `None`은 "reference not found" 오류가 난다. |
| `@exception 예외사항` | `@exception com.seulgae...NotFoundException 설명` | import하지 않은 예외는 전체 이름을 써야 javadoc이 찾는다. |
| 멤버 변수 순서 constant → static → primitive → reference | 적용하지 않았다. | 주석 형식이 아니라 코드 배치 규칙이다. 엔티티 필드는 테이블 컬럼 순서와 맞추는 편이 읽기 쉽다. |

## 예시
```java
/**
 * 해야 할 일 서비스.
 * 모든 메서드는 memberId 범위 안에서만 동작한다.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.todo.service.impl.TodoServiceImpl
 */
public interface TodoService {

    /**
     * 할 일을 수정한다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param todoId (Long) 할 일 ID
     * @param request (TodoRequestDTO) 수정 내용
     * @return 수정된 할 일
     * @exception com.seulgae.odyssey.global.error.NotFoundException 할 일이 없거나 다른 회원의 것일 때
     */
    TodoViewDTO update(Long memberId, Long todoId, TodoRequestDTO request);
```
```java
    /*
     * 아이디/비밀번호 검증 후 SecurityContext 를 세션에 저장한다.
     * 세션 고정 공격을 막기 위해 로그인 직후 세션 ID 를 새로 발급한다.
     */
    private MemberViewDTO authenticate(...)
```

## 실행한 명령과 결과
```
gradlew javadoc (1차) → FAILED: unmappable character for encoding x-windows-949
gradlew javadoc (2차) → FAILED: reference not found ×14   (@exception 에 import 안 된 예외 이름)
gradlew javadoc (3차) → BUILD SUCCESSFUL
gradlew test          → 16 tests, 0 failures
code_only_diff.py     → compared 77 files; code changed in: []
```
1. **인코딩 오류**
   - Windows의 javadoc은 소스를 기본 인코딩 MS949로 읽어서 한글 주석에서 실패했다.
   - `build.gradle`에서 compileJava와 javadoc을 모두 UTF-8로 고정했다.
   - 내일 만들 CI(Linux)에서도 인코딩이 일정하게 유지된다.
2. **참조 오류**
   - 문서 주석 안의 클래스 이름도 javadoc이 실제로 찾아본다.
   - 그래서 import하지 않은 예외는 패키지까지 포함한 전체 이름으로 썼다.
3. **doclint 설정**
   - `Xdoclint:all,-missing`: 형식 오류(잘못된 태그·참조·HTML)는 모두 검사한다.
   - 단, 주석이 없는 getter 같은 "누락" 경고는 끈다. public 위주로만 단다는 블로그 방침과 맞추기 위해서다.

## 작업 방법
- 77개 파일을 손으로 고치면 형식이 흔들리기 쉽다.
- 그래서 파일별 설명을 **명세(spec)**로 적고, 스크립트가 같은 틀로 렌더링해 넣었다. 형식을 통일하는 것이 블로그의 3번째 원칙이다.
- 마지막으로 javadoc 도구로 형식을 검증했다.

## 개념 복습
| 개념 | 한 줄 정리 |
|---|---|
| 문서 주석 `/** */` | javadoc이 읽어서 HTML API 문서로 만든다. 선언 바로 앞에 있어야 연결된다(어노테이션보다 위). |
| 구현 주석 `/* */`, `//` | 문서에 나오지 않는다. 구현 세부나 임시 메모용이다. |
| doclint | javadoc의 문법 검사기. 깨진 태그·참조를 빌드 단계에서 잡아낸다. |
| `{@code ...}` | 문서 주석 안에서 코드나 `@`로 시작하는 글자를 태그로 오해하지 않게 감싼다. |

## 남은 일
- 프론트엔드(JS)는 아직 바꾸지 않았다. JSDoc으로 같은 형식을 맞출지 결정해야 한다.
- CI/CD에서 `gradlew javadoc`을 검사 단계로 넣을 수 있다(오늘 CI 작업 때 검토).
