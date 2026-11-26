# 2026-11-26 #01 — 분석 가이드 커밋 · detach · push

## 작업 요약
- `docs/phase-01-project-analysis-guide.md`를 `navigator` 브랜치에 커밋했다.
- AI 작업 폴더(worktree)를 브랜치에서 떼어냈다(detach). 사용자가 IntelliJ에서 `navigator`를 바로 열 수 있게 하기 위해서다.
- `navigator`를 GitHub에 push했다. `main`과 `develop`은 건드리지 않았다.

## 등장인물: 폴더 두 개, 브랜치 하나
| 위치 | 용도 | 작업 전 | 작업 후 |
|---|---|---|---|
| `C:\IdeaProjects\seulgae-odyssey` | 사용자 main checkout | `develop` | `develop` |
| `.claude/worktrees/...navigator-...` | AI 작업용 worktree | `navigator` | detached HEAD (08c3804) |

- **worktree**: 저장소 하나(`.git`)에 작업 폴더를 여러 개 붙이는 기능이다.
- **규칙**: 한 브랜치는 동시에 한 폴더에서만 checkout할 수 있다.
  - 이 규칙 때문에 IntelliJ에서 "navigator is already used by worktree" 오류가 났었다.

## 실행한 명령과 의미

### 1) 커밋
```
git add docs/phase-01-project-analysis-guide.md
git commit -m "docs: Phase 01 프로젝트 분석 및 학습 가이드 추가" ...
```
| 명령 | 바뀌는 곳 |
|---|---|
| `git add` | **index**(스테이징 영역). 다음 커밋에 넣을 파일 목록에 올린다. |
| `git commit` | 새 커밋 객체 `08c3804`가 생긴다. `navigator` 브랜치 ref가 a30e1fc에서 08c3804로 한 칸 이동한다. |

- 커밋 메시지는 `type(scope): subject` 규칙을 따랐다. 문서 추가이므로 type은 `docs`다.

### 2) detach
```
git switch --detach
```
- **HEAD**는 원래 `navigator` 브랜치를 가리켰다. 이 명령 후에는 커밋 `08c3804`를 직접 가리킨다.
- 파일 내용은 그대로다. 같은 커밋이기 때문이다.
- 이 폴더가 더 이상 `navigator`를 점유하지 않으므로, 다른 폴더(IntelliJ)에서 `navigator`를 checkout할 수 있다.
- 주의: detached 상태에서 커밋하면 어느 브랜치에도 속하지 않는다. 그래서 커밋 전에는 반드시 브랜치로 돌아가야 한다.

### 3) push
```
git push origin navigator
To https://github.com/seulgae/seulgae-odyssey.git
   a30e1fc..08c3804  navigator -> navigator
```
- `origin`: 원격 저장소 주소의 별명이다. `git remote -v`로 확인할 수 있다.
- `navigator -> navigator`: 로컬 `navigator`를 원격 `navigator`로 보냈다는 뜻이다.
- `a30e1fc..08c3804`: 원격 브랜치가 한 커밋 앞으로 이동했다. 점 두 개는 **fast-forward**라는 뜻이다.
  - force push였다면 `+ a30e1fc...08c3804 (forced update)`로 표시된다.

## 확인 결과
```
git ls-remote --heads origin
  navigator  08c3804   ← 이번 push
  develop    80f2fd8   (변화 없음)
  main       80f2fd8   (변화 없음)

git branch -vv
  navigator  08c3804 [origin/navigator]   ← ahead/behind 없음 = 동기화됨
```
- `ls-remote`는 GitHub에 직접 물어본다. `branch -vv`는 로컬이 마지막으로 알고 있는 정보다.

## 개념 복습
| | `git commit` | `git push` |
|---|---|---|
| 바꾸는 곳 | 내 PC의 `.git` | GitHub |
| 다른 사람에게 보이나 | 아니요 | 예 |
| 되돌리기 | 쉬움 (amend, reset) | 어려움 (force push 필요, 이미 받아 간 사람이 있을 수 있음) |

- push 전에는 `--amend`로 메시지를 자유롭게 고쳐도 된다. push 후에는 고치지 않는다.
- push는 `develop`에 자동으로 반영되지 않는다. 브랜치는 각자의 ref다.
  - `develop`에 넣으려면 merge나 PR이 따로 필요하다.

## 남은 일
- `navigator`를 `develop`에 반영할지 결정해야 한다. merge 또는 PR은 사용자가 결정한다.
