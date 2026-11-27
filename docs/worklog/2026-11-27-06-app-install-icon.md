# 2026-11-27 #06 — 앱 설치 아이콘 (나침반)

## 작업 요약
- 휴대폰에서 "홈 화면에 추가 / 앱 설치"를 하면 **나침반 아이콘**이 나오도록 했다.
  - 나침반은 로그인 화면 브랜드 마크(`auth-brand-mark`)와 같은 모양이다.
- 웹 앱 매니페스트(`manifest.json`)와 아이콘 링크를 추가했다.
  - 안드로이드(Chrome), iOS(Safari), PC 브라우저 탭 아이콘에 모두 적용된다.

## 추가한 파일
| 파일 | 용도 |
|---|---|
| `frontend/public/manifest.json` | 앱 이름(Seulgae Odyssey / 홈 화면 이름 Odyssey), 시작 주소, 독립 실행(`standalone`), 아이콘 목록 |
| `frontend/public/icons/icon-192.png`, `icon-512.png` | 안드로이드 설치 아이콘. 로그인 마크처럼 모서리가 둥글고 테두리가 있다. |
| `frontend/public/icons/icon-maskable-512.png` | 안드로이드가 원·물방울 등 기기 모양으로 잘라 쓰는 아이콘. 꽉 찬 배경, 나침반은 가운데 안전 영역 안 |
| `frontend/public/icons/apple-touch-icon.png` (180) | iOS 홈 화면 아이콘. iOS가 모서리를 직접 둥글게 자르므로 정사각형 |
| `frontend/public/icons/icon.svg`, `favicon-32.png` | 브라우저 탭 아이콘 |
| `frontend/scripts/generate-app-icons.py` | 위 아이콘을 다시 만드는 스크립트 (Pillow 필요) |
| `frontend/index.html` | `manifest`, `icon`, `apple-touch-icon` 링크 추가 |

## 디자인 기준
- 나침반 모양: MUI `ExploreRounded`의 좌표를 그대로 썼다(원 반지름 10, 바늘 구멍, 가운데 점).
- 색: 로그인 브랜드 마크의 반투명 색을 앱 아이콘에 맞게 **불투명**하게 옮겼다.
  - 바탕: `#5A9A80` → `#3E7561` 그라데이션
  - 테두리: `#82AE96`
  - 나침반: `#DEF6D7`
- 모서리: 로그인 마크 비율(46px 상자에 15px)과 같다.

## 확인
- `npm run lint`, `npm run build` 통과. `dist/`에 `manifest.json`과 `icons/` 6개가 포함됐다.
  - 프론트 Docker 이미지가 `dist`를 그대로 nginx로 내보내므로 별도 설정은 없다.
- 개발 서버에서 매니페스트를 읽고 아이콘 4개와 iOS 아이콘을 요청했다. 모두 200이었고, 실제 크기도 선언(192·512)과 같았다.
- SVG 아이콘이 브라우저에서 PNG와 같은 모양으로 그려지는 것을 확인했다.
- **확인하지 못한 것**: 실제 휴대폰에 설치되는 모습. 배포된 뒤 폰에서 직접 확인해야 한다.

## 폰에서 설치하는 방법 (배포 후)
- 안드로이드 Chrome: 메뉴(⋮) → **앱 설치** 또는 **홈 화면에 추가**
- iPhone Safari: 공유 버튼 → **홈 화면에 추가**
- 이미 홈 화면에 추가해 둔 경우에는 아이콘이 바로 바뀌지 않을 수 있다. 지우고 다시 추가한다.

## 개념 복습
| 개념 | 한 줄 정리 |
|---|---|
| 웹 앱 매니페스트 | 브라우저에게 "이 사이트를 앱처럼 설치할 때 쓸 이름·아이콘·화면 방식"을 알려 주는 JSON 파일 |
| `display: standalone` | 설치한 앱을 열면 주소창 없이 앱처럼 보인다. |
| maskable 아이콘 | 안드로이드가 기기별 모양으로 잘라 쓰는 아이콘. 잘려도 괜찮게 가운데 80% 안에 핵심 그림을 둔다. |
| apple-touch-icon | iOS가 매니페스트 아이콘 대신 쓰는 홈 화면 아이콘 |
| HTTPS | 안드로이드의 "앱 설치"는 HTTPS 사이트에서만 뜬다. 운영 nginx 설정이 HTTPS 뒤에 있으므로 조건을 만족한다. |
