/**
 * AI 가 인용한 근거 문장이 글의 어느 본문 블록(data-block-index)에 있는지 찾습니다.
 *
 * @author 길태형
 */

/* 공백과 마크다운 기호(* ` _ # >)를 빼고 비교합니다 */
const strip = (s) => String(s ?? "").replace(/[\s*`_#>]/g, "");

/* 문장 글자 기준으로 근거로 인정하는 최소 겹침 비율 */
const MIN_OVERLAP = 0.6;

/* 두 글자열의 가장 긴 공통 부분 문자열 길이 */
function longestCommon(a, b) {
  let best = 0;
  let prev = new Array(b.length + 1).fill(0);
  for (let i = 1; i <= a.length; i++) {
    const row = new Array(b.length + 1).fill(0);
    for (let j = 1; j <= b.length; j++) {
      if (a[i - 1] === b[j - 1]) {
        row[j] = prev[j - 1] + 1;
        if (row[j] > best) best = row[j];
      }
    }
    prev = row;
  }
  return best;
}

/**
 * 근거 문장이 들어 있는 블록 번호를 찾습니다. 그대로 들어 있는 블록이 먼저이고, 없으면
 * 가장 긴 공통 부분이 문장의 60% 이상인 블록 중 가장 많이 겹치는 블록입니다.
 *
 * @param {string} quote 근거 문장
 * @param {Array<{index:number,text:string}>} blocks 본문 블록
 * @return {number|null} 블록 번호, 못 찾으면 null
 */
export function findSourceBlock(quote, blocks) {
  const q = strip(quote);
  if (!q || !Array.isArray(blocks)) return null;
  const exact = blocks.find((b) => strip(b.text).includes(q));
  if (exact) return exact.index;
  let best = null;
  let bestRatio = MIN_OVERLAP;
  for (const b of blocks) {
    const ratio = longestCommon(q, strip(b.text)) / q.length;
    if (ratio >= bestRatio && (best === null || ratio > bestRatio)) {
      best = b.index;
      bestRatio = ratio;
    }
  }
  return best;
}

/**
 * 화면에 그려진 글 본문에서 블록 번호와 글자를 모읍니다.
 *
 * @param {Element|null} root 본문을 감싼 요소
 * @return {Array<{index:number,text:string}>} 블록 목록
 */
export function collectBlocks(root) {
  if (!root) return [];
  return [...root.querySelectorAll("[data-block-index]")].map((el) => ({
    index: Number(el.getAttribute("data-block-index")),
    text: el.textContent ?? "",
  }));
}
