const KINDS = { NOTE: ["note", "참고"], TIP: ["tip", "팁"], WARNING: ["warning", "주의"] };
const MARKER = /^\[!(NOTE|TIP|WARNING)\][ \t]*(?:\r?\n|$)/i;

function transform(node) {
  if (node.type === "blockquote") {
    const first = node.children?.[0];
    const text = first?.type === "paragraph" ? first.children?.[0] : null;
    const m = text?.type === "text" ? MARKER.exec(text.value) : null;
    if (m) {
      const [kind, label] = KINDS[m[1].toUpperCase()];
      text.value = text.value.slice(m[0].length);
      if (text.value === "") first.children.shift();
      if (first.children.length === 0) node.children.shift();
      node.data = { ...node.data, hName: "aside", hProperties: { className: ["callout", `callout-${kind}`] } };
      node.children.unshift({
        type: "paragraph",
        data: { hProperties: { className: ["callout-title"] } },
        children: [{ type: "text", value: label }],
      });
    }
  }
  node.children?.forEach(transform);
}

/** `> [!NOTE|TIP|WARNING]` 인용을 `<aside class="callout callout-note">` 로 바꾸는 remark 플러그인. */
export default function remarkCallout() {
  return (tree) => transform(tree);
}
