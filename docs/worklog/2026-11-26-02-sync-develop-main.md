# 2026-11-26 #02 — 작업 로그 커밋, develop·main에 반영

## 작업 요약
- `docs/worklog/`를 만들고 #01 기록을 `navigator`에 커밋했다.
- push 한 번으로 원격 `navigator`, `develop`, `main`을 모두 같은 커밋(`4a572d5`)으로 맞췄다.
  - 세 브랜치 모두 **fast-forward**다. 기존 기록을 지우거나 덮어쓴 것은 없다.
- 결과적으로 Phase 01 커밋 전체(빌드 환경 + 문서 3개)가 `develop`과 `main`에도 들어갔다.

## 반영 전 확인
fast-forward가 가능한지, 사용자 작업과 겹치지 않는지 먼저 확인했다.

```
git merge-base --is-ancestor origin/develop 08c3804   → 성공 (조상이다)
git merge-base --is-ancestor origin/main    08c3804   → 성공
git diff --stat 80f2fd8 08c3804 -- .idea README.md    → 출력 없음
```
- `merge-base --is-ancestor A B`는 "A가 B의 과거에 있나?"를 묻는다. 성공하면 A를 B까지 그냥 앞으로 당길 수 있다. 이것이 fast-forward다.
- 사용자 폴더(develop)에는 커밋하지 않은 `README.md`와 `.idea/*` 변경이 있었다.
  - 새 커밋들은 이 파일들을 건드리지 않는다.
  - 그래서 나중에 pull할 때 충돌이 나지 않는다.

## 실행한 명령과 의미

### 1) 브랜치로 돌아와서 커밋
```
git switch navigator
git add docs/worklog/2026-11-26-01-analysis-guide-commit-push.md
git commit           → 4a572d5 docs(worklog): 분석 가이드 커밋·push 과정 기록 추가
```
- AI 작업 폴더는 detached 상태였다. 커밋이 브랜치에 남도록 먼저 `navigator`로 돌아왔다.
- 커밋 후 `[ahead 1]`이 표시됐다. 로컬이 원격보다 커밋 1개 앞서 있다는 뜻이다.

### 2) 한 번에 세 브랜치로 push
```
git push origin navigator navigator:develop navigator:main

   80f2fd8..4a572d5  navigator -> develop
   80f2fd8..4a572d5  navigator -> main
   08c3804..4a572d5  navigator -> navigator
```
- `navigator:develop`은 **refspec**이다. 형식은 `로컬브랜치:원격브랜치`다.
  - 로컬 `navigator`가 가리키는 커밋으로 원격 `develop`을 옮기라는 뜻이다.
  - 로컬 `develop` 브랜치는 checkout하지 않았다. 사용자 폴더가 쓰고 있기 때문이다.
- 출력 읽기:
  - `develop`과 `main`은 80f2fd8(최초 커밋)에서 4a572d5로 4칸 앞으로 이동했다.
  - `navigator`는 1칸 이동했다.
  - 점 두 개(`..`)이고 `+`가 없으므로 강제 덮어쓰기가 아니다.
- 원격은 fast-forward가 아닌 push를 기본으로 거부한다. 거부 없이 성공했다는 것이 곧 안전한 이동이었다는 증거다.

## 확인 결과
아래 "마무리 상태" 절 참고.

## 개념 복습
| 개념 | 뜻 |
|---|---|
| fast-forward | 브랜치 포인터를 앞으로 당기기만 한다. 새 merge 커밋이 생기지 않는다. |
| refspec `a:b` | 로컬 a의 커밋으로 원격 b를 갱신한다. |
| 원격 브랜치 vs 로컬 브랜치 | GitHub의 `develop`이 바뀌어도 내 PC의 `develop`은 그대로다. `git pull`을 해야 따라온다. |
| merge/PR 대신 이렇게 한 이유 | 혼자 쓰는 저장소이고, 세 브랜치가 한 줄로 이어져 있었기 때문이다. 팀 프로젝트라면 PR로 리뷰를 거친다. |

## 남은 일 (사용자 쪽)
사용자 폴더 `C:\IdeaProjects\seulgae-odyssey`는 아직 옛 `develop`(80f2fd8)에 있다. 다음 명령으로 받아오면 된다.
```
git pull --ff-only
```
- `--ff-only`는 fast-forward가 불가능하면 merge하지 않고 멈추라는 옵션이다. 실수로 merge 커밋이 생기는 것을 막는다.
- 커밋하지 않은 `README.md`와 `.idea` 변경은 그대로 남는다.

## 마무리 상태
이 문서(#02)도 같은 방식으로 커밋하고 세 브랜치에 push했다. 그래서 최종 커밋은 4a572d5의 다음 커밋이다. 실제 해시는 `git log -1`로 확인할 수 있다.
