const OPEN = /^<details>[ \t]*\r?\n[ \t]*<summary>([^<>\n]*)<\/summary>[ \t]*$/;
const CLOSE = /^<\/details>$/;
const isOpen = (n) => n.type === "html" && OPEN.test(n.value.trim());
const isClose = (n) => n.type === "html" && CLOSE.test(n.value.trim());

function transform(parent) {
  const kids = parent.children;
  if (!kids) return;
  for (let i = 0; i < kids.length; i += 1) {
    if (!isOpen(kids[i])) continue;
    let depth = 1;
    let end = -1;
    for (let j = i + 1; j < kids.length; j += 1) {
      if (isOpen(kids[j])) depth += 1;
      else if (isClose(kids[j]) && --depth === 0) { end = j; break; }
    }
    if (end < 0) continue; // 닫는 태그가 없으면 그대로 둡니다.
    const title = OPEN.exec(kids[i].value.trim())[1];
    const summary = { type: "paragraph", data: { hName: "summary" }, children: [{ type: "text", value: title }] };
    const wrapper = { type: "details", data: { hName: "details" }, children: [summary, ...kids.slice(i + 1, end)] };
    kids.splice(i, end - i + 1, wrapper);
  }
  kids.forEach(transform);
}

/**
 * 편집기 `접기` 조각이 만드는 정확한 형태만 <details><summary> 로 바꿉니다.
 * (`<details>` 줄 + `<summary>글</summary>` + 내용 + `</details>`) 속성이 붙은 태그나 그 밖의 HTML 은 그대로 둡니다.
 */
export default function remarkDetails() {
  return (tree) => transform(tree);
}
