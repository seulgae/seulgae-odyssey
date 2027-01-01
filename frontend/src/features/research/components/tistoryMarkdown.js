/**
 * 슬개 블로그 글(markdown)을 티스토리 "마크다운" 모드에 붙여 넣을 수 있게 바꿉니다.
 *  - 블로그 안 다른 글 링크(/posts/slug, 예전 /blog/slug)는 티스토리에서 주소가 달라 깨지므로 굵은 제목 텍스트로 바꿉니다.
 *    "이전 글·다음 글·전체 목차" 처럼 이름만 있는 링크는 "이전 글: **제목**" 형태로 둡니다.
 *    한 줄에 "전체 목차: … · 이전 글: … · 다음 글: …" 처럼 이어진 안내는 목록으로 나눕니다.
 *  - 체크리스트(- [ ], - [x])는 티스토리에서 그대로 보이지 않을 수 있어 ☐·☑ 로 바꿉니다.
 *  - 외부 링크·코드 블록·표는 그대로 둡니다. 코드 블록 안의 내용은 바꾸지 않습니다.
 */
const INTERNAL_LINK = /\[([^\]]+)\]\(\/(?:posts|blog)\/([a-z0-9-]+)\/?(?:#[^)]*)?\)/g;
const NAV_LABELS = new Set(["이전 글", "다음 글", "전체 목차", "이전 포스트", "다음 포스트"]);

/** 본문에서 블로그 안 다른 글 slug 목록을 뽑습니다(코드 블록 제외). */
export function internalSlugs(markdown) {
  const slugs = new Set();
  splitFences(markdown).forEach(({ code, text }) => {
    if (code) return;
    for (const m of text.matchAll(INTERNAL_LINK)) slugs.add(m[2]);
  });
  return [...slugs];
}

/** 코드 블록(``` · ~~~) 안과 밖을 나눕니다. */
function splitFences(markdown) {
  const parts = [];
  let buffer = [];
  let fence = null;
  const flush = (code) => {
    if (buffer.length) parts.push({ code, text: buffer.join("\n") });
    buffer = [];
  };
  for (const line of (markdown ?? "").split("\n")) {
    const open = /^\s*(```+|~~~+)/.exec(line);
    if (!fence && open) { flush(false); fence = open[1][0]; buffer.push(line); continue; }
    if (fence && open && open[1][0] === fence) { buffer.push(line); flush(true); fence = null; continue; }
    buffer.push(line);
  }
  flush(Boolean(fence));
  return parts;
}

/**
 * @param {string} markdown 글 본문
 * @param {Record<string,string>} titles slug → 제목 (모르는 slug 는 링크 글자만 남깁니다)
 */
export function toTistoryMarkdown(markdown, titles = {}) {
  return splitFences(markdown).map(({ code, text }) => {
    if (code) return text;
    return text
      .replace(INTERNAL_LINK, (_, label, slug) => {
        const title = titles[slug];
        if (!title) return label;
        if (NAV_LABELS.has(label.trim())) return `${label.trim()}: **${title}**`;
        if (label.trim() === title.trim()) return `**${title}**`;
        return `${label}(**${title}**)`;
      })
      .replace(/^(?:(?:전체 목차|이전 글|다음 글|이전 포스트|다음 포스트): \*\*[^*]+\*\*(?: · )?)+$/gm,
        (line) => line.split(" · ").map((item) => `- ${item}`).join("\n"))
      .replace(/^(\s*[-*]) \[ \] /gm, "$1 ☐ ")
      .replace(/^(\s*[-*]) \[[xX]\] /gm, "$1 ☑ ");
  }).join("\n").trim() + "\n";
}
