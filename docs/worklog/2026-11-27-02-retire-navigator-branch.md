# 2026-11-27 #02 — navigator 브랜치 정리, develop 직접 작업으로 전환

## 작업 요약
- 혼자 하는 프로젝트라 "navigator에서 작업 → develop·main에 반영"하는 단계가 번거로웠다. 그래서 앞으로는 **develop에서 바로 작업**하기로 했다.
- `navigator` 브랜치를 내 PC와 GitHub에서 모두 지웠다.
  - 지우기 전에 develop과 같은 커밋(`990881d`)인지 확인했으므로 잃은 커밋은 없다.

## 실행한 명령과 의미
```
git branch --merged origin/develop      → navigator 가 목록에 있음 (develop 에 이미 다 들어 있음)
git branch -d navigator                 → Deleted branch navigator (was 990881d).
git push origin --delete navigator      → - [deleted]  navigator
```
| 명령 | 바뀌는 곳 | 설명 |
|---|---|---|
| `git branch --merged X` | 없음 (조회) | X에 이미 합쳐진 브랜치 목록. 여기 있으면 지워도 커밋이 사라지지 않는다. |
| `git branch -d navigator` | 내 PC의 브랜치 이름표 | `-d`는 합쳐지지 않은 브랜치면 삭제를 거부하는 안전한 삭제다. 강제 삭제는 `-D`. |
| `git push origin --delete navigator` | GitHub의 브랜치 이름표 | 원격 브랜치를 지운다. 같은 커밋이 develop과 main에 남아 있어서 기록은 그대로다. |

- 브랜치는 **커밋을 가리키는 이름표**일 뿐이다. 이름표를 지워도 다른 브랜치가 같은 커밋을 가리키고 있으면 커밋은 남는다.

## 앞으로의 작업 방식
```
[사용자 폴더]  C:\IdeaProjects\seulgae-odyssey          → develop (IntelliJ)
[AI 작업 폴더] .claude\worktrees\...                     → origin/develop 을 detached 로 받아 작업
```
1. 작업 시작: `git fetch origin` → `git switch --detach origin/develop` (최신 develop에서 시작)
2. 작업·커밋(사용자 승인 후) → `git push origin HEAD:develop`
3. 사용자 폴더: `git pull --ff-only`로 받기
4. main 반영은 따로 물어보고 진행한다.

- AI 작업 폴더에서 develop을 직접 checkout하지 않는 이유: 한 브랜치는 한 폴더에서만 checkout할 수 있다. develop은 이미 사용자 폴더(IntelliJ)가 쓰고 있다.
- `HEAD:develop`은 "지금 내 위치(HEAD)의 커밋으로 원격 develop을 갱신하라"는 refspec이다.
  - fast-forward일 때만 성공한다.
  - 사용자가 그 사이에 develop에 push했다면 거절되고, 그때는 최신 develop 위로 다시 올린 뒤 push한다.

## 확인 결과
```
git ls-remote --heads origin
  develop  990881d
  main     990881d        ← navigator 없음
```
