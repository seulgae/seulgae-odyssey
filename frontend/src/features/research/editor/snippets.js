/** 코드 블록에서 고를 수 있는 언어. */
export const CODE_LANGS = ["java", "sql", "js", "ts", "bash", "yaml", "json", "xml", "text"];

/** 언어를 정한 코드 블록 조각. */
export function codeSnippet(lang = "java") {
  return "```" + lang + "\n$SELECTION$CURSOR\n```";
}

/** 도구 막대의 삽입 조각. text 의 $SELECTION/$CURSOR 는 insertSnippet 이 풉니다. */
export const SNIPPETS = [
  { id: "code", block: true, label: "코드", text: codeSnippet("java") },
  { id: "note", block: true, label: "참고", text: "> [!NOTE]\n> " },
  { id: "tip", block: true, label: "팁", text: "> [!TIP]\n> " },
  { id: "warning", block: true, label: "주의", text: "> [!WARNING]\n> " },
  { id: "table", block: true, label: "표", text: "| 항목 | 설명 | 비고 |\n| --- | --- | --- |\n| $CURSOR |  |  |" },
  { id: "image", label: "이미지", text: "![설명](URL)" },
  { id: "details", block: true, label: "접기", text: "<details>\n<summary>제목</summary>\n\n$CURSOR\n\n</details>" },
  { id: "quote", block: true, label: "인용", text: "> $SELECTION$CURSOR" },
];

export const snippetById = (id) => SNIPPETS.find((s) => s.id === id);
