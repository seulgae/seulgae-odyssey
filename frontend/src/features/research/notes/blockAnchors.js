/**
 * 필기를 붙일 본문 블록 표시. markdown 을 그린 HTML 트리(hast)에서 제목·문단·목록 항목·코드·표·인용에
 * 문서 순서대로 data-block-index 와 글자 해시(data-block-hash)를 붙입니다. 화면 폭과 관계없이 같은 번호가 나옵니다.
 *
 * @author 길태형
 * @version 1.0, 손글씨 필기 추가
 */

/** 필기를 붙일 수 있는 블록 태그. */
export const BLOCK_TAGS = new Set(["h1", "h2", "h3", "h4", "h5", "h6", "p", "li", "pre", "table", "blockquote"]);

/**
 * 블록 글자의 FNV-1a 32비트 해시(16진수 8자리). 공백 차이(줄바꿈·연속 공백)는 무시합니다.
 *
 * @param {string} text 블록 글자
 * @returns {string} 16진수 해시
 */
export function hashText(text) {
  const normalized = String(text ?? "").replace(/\s+/g, " ").trim();
  let hash = 0x811c9dc5;
  for (let i = 0; i < normalized.length; i += 1) {
    hash ^= normalized.charCodeAt(i);
    hash = Math.imul(hash, 0x01000193) >>> 0;
  }
  return hash.toString(16).padStart(8, "0");
}

/* hast 노드의 글자만 모읍니다 */
function textOf(node) {
  if (node.type === "text") return node.value;
  return (node.children ?? []).map(textOf).join("");
}

/**
 * rehype 플러그인: 블록 태그에 data-block-index·data-block-hash 를 붙입니다.
 *
 * @returns {(tree: object) => void} 트리 변환 함수
 */
export default function rehypeBlockAnchors() {
  return (tree) => {
    let index = 0;
    const visit = (node) => {
      if (node.type === "element" && BLOCK_TAGS.has(node.tagName)) {
        node.properties = { ...node.properties, dataBlockIndex: index, dataBlockHash: hashText(textOf(node)) };
        index += 1;
      }
      (node.children ?? []).forEach(visit);
    };
    visit(tree);
  };
}
