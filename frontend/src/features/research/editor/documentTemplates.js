/** 빈 글에서 고를 수 있는 문서 틀. */
export const DOCUMENT_TEMPLATES = [
  {
    id: "troubleshooting",
    label: "트러블슈팅",
    body: "## 문제\n\n\n## 원인\n\n\n## 해결\n\n\n## 배운 점\n\n",
  },
  {
    id: "retrospective",
    label: "회고",
    body: "## 배경\n\n\n## 잘한 점\n\n\n## 아쉬운 점\n\n\n## 다음\n\n",
  },
  {
    id: "tech-note",
    label: "기술 노트",
    body: "## 개요\n\n\n## 핵심 개념\n\n\n## 예제 코드\n\n```java\n\n```\n\n## 정리\n\n",
  },
];
