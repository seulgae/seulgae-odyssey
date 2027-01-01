/**
 * 글 편집기에 조각(snippet)을 끼워 넣습니다.
 * snippet 안의 $SELECTION 은 선택한 글, $CURSOR 는 넣은 뒤 커서 위치입니다.
 * 선택 영역이 있는데 snippet 에 $SELECTION 이 없으면 선택한 글은 지우지 않고 그 뒤에 넣습니다.
 * options.block 이면 줄 중간에 넣을 때 앞뒤에 줄바꿈을 보태 markdown 블록이 깨지지 않게 합니다.
 * 인용(`> $SELECTION`)은 선택한 모든 줄에 `> ` 를 붙입니다.
 * 반환: { text: 새 본문, cursor: 새 커서 위치 }
 */
export function insertSnippet(text, selStart, selEnd, snippet, { block = false } = {}) {
  const start = Math.max(0, Math.min(selStart, selEnd));
  const end = Math.min(text.length, Math.max(selStart, selEnd));
  const selected = text.slice(start, end);
  const keepsSelection = !snippet.includes("$SELECTION");

  const [head, ...rest] = snippet.split("$CURSOR");
  const quoted = selected.replace(/\r?\n/g, "\n> ");
  const fill = (s) => s
    .replace(/(^|\n)> \$SELECTION/g, (m, nl) => `${nl}> ${quoted}`)
    .split("$SELECTION").join(selected);
  let before = fill(head);
  let after = fill(rest.join(""));

  const prefix = text.slice(0, keepsSelection ? end : start);
  const suffix = text.slice(end);
  if (block) {
    if (prefix && !prefix.endsWith("\n")) before = "\n" + before;
    if (suffix && !suffix.startsWith("\n")) after += "\n";
  }
  return {
    text: prefix + before + after + suffix,
    cursor: prefix.length + before.length,
  };
}
