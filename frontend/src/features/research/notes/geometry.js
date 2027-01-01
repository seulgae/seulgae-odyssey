/**
 * 필기 위치 계산. 블록 사각형(본문 상자 기준 px)과 필기의 블록 상대 위치 사이를 오갑니다.
 * 기준점 = (블록 왼쪽 + anchorX × 폭, 블록 위 + anchorY × 높이), 획 좌표·굵기 배율 = 현재 폭 / refWidth.
 *
 * @author 길태형
 * @version 1.0, 손글씨 필기 추가
 */

/**
 * 본문 상자 안의 블록 사각형을 모읍니다(상자 왼쪽 위 기준 px).
 *
 * @param {HTMLElement} container 본문 상자(.note-surface)
 * @returns {{index:number, hash:string, left:number, top:number, width:number, height:number}[]} 블록 목록
 */
export function collectBlocks(container) {
  if (!container) return [];
  const base = container.getBoundingClientRect();
  return [...container.querySelectorAll("[data-block-index]")].map((el) => {
    const r = el.getBoundingClientRect();
    return {
      index: Number(el.dataset.blockIndex),
      hash: el.dataset.blockHash,
      left: r.left - base.left,
      top: r.top - base.top,
      width: r.width,
      height: r.height,
    };
  });
}

/**
 * 점이 들어가는 가장 안쪽(가장 작은) 블록을 고릅니다. 세로로만 봅니다(여백에 쓴 메모도 그 줄의 블록에 붙도록).
 * 들어가는 블록이 없으면 세로로 가장 가까운 블록입니다.
 *
 * @param {object[]} blocks 블록 목록
 * @param {number} x 상자 기준 x
 * @param {number} y 상자 기준 y
 * @returns {object|null} 고른 블록
 */
export function findBlockAt(blocks, x, y) {
  if (blocks.length === 0) return null;
  const inside = blocks.filter((b) => y >= b.top && y <= b.top + b.height);
  const pool = inside.length > 0 ? inside : blocks;
  const distance = (b) => (y < b.top ? b.top - y : y > b.top + b.height ? y - b.top - b.height : 0);
  const horizontal = (b) => (x < b.left ? b.left - x : x > b.left + b.width ? x - b.left - b.width : 0);
  return pool.reduce((best, b) => {
    const key = [distance(b), horizontal(b) > 0 ? 1 : 0, b.width * b.height];
    const bestKey = [distance(best), horizontal(best) > 0 ? 1 : 0, best.width * best.height];
    for (let i = 0; i < key.length; i += 1) {
      if (key[i] !== bestKey[i]) return key[i] < bestKey[i] ? b : best;
    }
    return best;
  });
}

/**
 * 블록 안의 점을 블록 상대 위치로 바꿉니다.
 *
 * @param {object} block 블록
 * @param {number} x 상자 기준 x
 * @param {number} y 상자 기준 y
 * @returns {{blockIndex:number, blockHash:string, anchorX:number, anchorY:number, refWidth:number}} 블록 위치
 */
export function toAnchor(block, x, y) {
  const width = Math.max(block.width, 1);
  const height = Math.max(block.height, 1);
  return {
    blockIndex: block.index,
    blockHash: block.hash,
    anchorX: (x - block.left) / width,
    anchorY: (y - block.top) / height,
    refWidth: width,
  };
}

/**
 * 필기를 붙일 블록을 찾습니다. 순번과 해시가 같으면 그 블록, 순번 자리의 글이 바뀌었으면
 * 같은 해시의 블록(가장 가까운 순번)으로 옮기고, 그래도 없으면 원래 순번(없으면 마지막) 블록에 stale 로 둡니다.
 *
 * @param {{blockIndex:number, blockHash:string}} anchor 필기의 블록 위치
 * @param {object[]} blocks 블록 목록
 * @param {number} shift 글자가 바뀐 경우 순번을 밀 칸 수(estimateShift)
 * @returns {{block: object, stale: boolean, moved: boolean}|null} 찾은 블록(블록이 없으면 null)
 */
export function resolveBlock(anchor, blocks, shift = 0) {
  if (blocks.length === 0) return null;
  const atIndex = blocks.find((b) => b.index === anchor.blockIndex);
  if (atIndex && atIndex.hash === anchor.blockHash) return { block: atIndex, stale: false, moved: false };
  const same = blocks.filter((b) => b.hash === anchor.blockHash);
  if (same.length > 0) {
    const nearest = same.reduce((a, b) => (Math.abs(b.index - anchor.blockIndex) < Math.abs(a.index - anchor.blockIndex) ? b : a));
    return { block: nearest, stale: false, moved: true };
  }
  const guess = anchor.blockIndex + shift;
  const fallback = blocks.find((b) => b.index === guess) ?? atIndex ?? blocks.reduce((a, b) => (b.index > a.index ? b : a));
  return { block: fallback, stale: true, moved: false };
}

/**
 * 글자가 바뀐 블록이 지금 몇 번째쯤일지 가늠합니다. 위에 문단이 들어오거나 빠지면 순번이 밀리므로,
 * 제자리를 찾은 다른 필기 가운데 바로 앞(순번이 같거나 작은 것)이 밀린 만큼 함께 밉니다.
 *
 * @param {number} index 바뀐 블록의 저장된 순번
 * @param {{from:number, to:number}[]} found 제자리를 찾은 필기들의 저장 순번 → 지금 순번
 * @returns {number} 밀린 칸 수
 */
export function estimateShift(index, found) {
  if (found.length === 0) return 0;
  const before = found.filter((f) => f.from <= index);
  const pick = before.length > 0
    ? before.reduce((a, b) => (b.from > a.from ? b : a))
    : found.reduce((a, b) => (b.from < a.from ? b : a));
  return pick.to - pick.from;
}

/**
 * 필기의 현재 화면 배치(기준점과 배율)를 계산합니다.
 *
 * @param {object} note 필기(blockIndex, blockHash, anchorX, anchorY, refWidth)
 * @param {object[]} blocks 블록 목록
 * @param {number} shift 글자가 바뀐 경우 순번을 밀 칸 수(estimateShift)
 * @returns {{originX:number, originY:number, scale:number, stale:boolean, moved:boolean, block:object}|null} 배치
 */
export function layoutNote(note, blocks, shift = 0) {
  const found = resolveBlock(note, blocks, shift);
  if (!found) return null;
  const { block } = found;
  return {
    originX: block.left + note.anchorX * block.width,
    originY: block.top + note.anchorY * block.height,
    scale: block.width / (note.refWidth || block.width || 1),
    stale: found.stale,
    moved: found.moved,
    block,
  };
}

/**
 * 화면 점을 필기 좌표(기준점에서의 거리, refWidth 기준 px)로 바꿉니다.
 *
 * @param {{originX:number, originY:number, scale:number}} layout 배치
 * @param {number} x 상자 기준 x
 * @param {number} y 상자 기준 y
 * @returns {[number, number]} 필기 좌표
 */
export function toLocal(layout, x, y) {
  return [(x - layout.originX) / layout.scale, (y - layout.originY) / layout.scale];
}

/**
 * 필기 좌표 점들을 화면 점으로 바꿉니다(필압은 그대로).
 *
 * @param {{originX:number, originY:number, scale:number}} layout 배치
 * @param {number[][]} points [x, y, 필압] 목록
 * @returns {number[][]} 화면 점 목록
 */
export function toScreen(layout, points) {
  return points.map(([x, y, p]) => [layout.originX + x * layout.scale, layout.originY + y * layout.scale, p ?? 0.5]);
}

/**
 * 점 목록의 바깥 사각형.
 *
 * @param {number[][]} points 점 목록
 * @returns {{left:number, top:number, right:number, bottom:number}} 사각형
 */
export function boundsOf(points) {
  let left = Infinity; let top = Infinity; let right = -Infinity; let bottom = -Infinity;
  for (const [x, y] of points) {
    left = Math.min(left, x); top = Math.min(top, y); right = Math.max(right, x); bottom = Math.max(bottom, y);
  }
  return { left, top, right, bottom };
}
