# 2026-11-27 #04 — 로그인 팝업 부제 한글화

## 작업 요약
- 로그인/회원가입 팝업의 로고 아래 부제를 바꿨다.
  - 변경 전: `Until I find my harbor.`
  - 1차 변경: `나의 항구를 찾을 때까지.` (직역)
  - 최종: `내 항구를 찾는 그날까지.` (사용자 선택 — 여운이 남는 표현)
- 파일: `frontend/src/features/auth/AuthDialog.jsx` (1줄)

## 바꾸지 않은 곳
- 같은 문구는 두 곳에 더 남아 있다. 요청 범위가 로그인 화면이어서 그대로 두었다.
  - `frontend/index.html`의 `<meta name="description">`: 검색·링크 미리보기에 쓰이는 설명이다.
  - `backend/build.gradle`의 `description`: 프로젝트 설명이다.

## 확인
- `npm run lint`, `npm run build` 통과
- 브라우저에서 로그아웃 상태로 첫 화면을 열어 팝업 부제가 바뀐 문구로 나오는 것을 확인했다. (1차·최종 모두)

## 작업 방식 (develop 직접 작업)
```
git fetch origin                     → 최신 develop(f30fa80)에서 시작
(수정·검증)
git push origin HEAD:develop         → 승인 후 develop 에 바로 반영
```
