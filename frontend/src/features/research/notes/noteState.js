/**
 * 필기 상태와 되돌리기 기록(순수 함수). 상태는 { groups, past, future } 이고,
 * 획을 더하거나 지우면 이전 groups 를 past 에 쌓습니다. 반영함·다시 고정은 기록 전체에 함께 적용해
 * 되돌리기로 획을 되살려도 그 표시는 바뀌지 않게 합니다.
 *
 * @author 길태형
 * @version 1.0, 손글씨 필기 추가
 */

/** 되돌리기 기록 최대 개수. */
export const HISTORY_LIMIT = 100;

/**
 * 서버 필기를 화면 묶음으로 바꿉니다.
 *
 * @param {object} note 서버 필기
 * @returns {object} 묶음(key 는 화면 안에서만 쓰는 식별자)
 */
export function fromServer(note) {
  return {
    key: `n${note.id}`,
    id: note.id,
    blockIndex: note.blockIndex,
    blockHash: note.blockHash,
    anchorX: note.anchorX,
    anchorY: note.anchorY,
    refWidth: note.refWidth,
    tool: note.tool,
    color: note.color,
    width: note.width,
    strokes: note.strokes,
    resolved: Boolean(note.resolved),
  };
}

/**
 * 처음 상태.
 *
 * @param {object[]} groups 묶음 목록
 * @returns {{groups: object[], past: object[][], future: object[][]}} 상태
 */
export function initialState(groups = []) {
  return { groups, past: [], future: [] };
}

/* groups 를 바꾸고 이전 것을 기록에 쌓습니다 */
function commit(state, groups) {
  return { groups, past: [...state.past, state.groups].slice(-HISTORY_LIMIT), future: [] };
}

/**
 * 획 하나를 더합니다. groupKey 묶음이 있으면 거기에, 없으면 newGroup 으로 새 묶음을 만듭니다.
 *
 * @param {object} state 상태
 * @param {{groupKey?: string, newGroup?: object, stroke: number[][]}} action 더할 획
 * @returns {object} 새 상태
 */
export function addStroke(state, { groupKey, newGroup, stroke }) {
  const existing = groupKey && state.groups.find((g) => g.key === groupKey);
  if (existing) {
    return commit(state, state.groups.map((g) => (g.key === groupKey ? { ...g, strokes: [...g.strokes, stroke] } : g)));
  }
  return commit(state, [...state.groups, { ...newGroup, strokes: [stroke] }]);
}

/**
 * 획들을 지웁니다. 획이 모두 지워진 묶음은 없앱니다.
 *
 * @param {object} state 상태
 * @param {{key: string, stroke: number[][]}[]} hits 지울 획(묶음 key 와 획 배열 자체, 순번이 밀려도 안전하게 같은 객체로 찾음)
 * @param {boolean} merge true 면 같은 지우개 동작으로 보고 기록을 새로 쌓지 않습니다
 * @returns {object} 새 상태
 */
export function eraseStrokes(state, hits, merge = false) {
  if (hits.length === 0) return state;
  const groups = state.groups
    .map((g) => {
      const remove = new Set(hits.filter((h) => h.key === g.key).map((h) => h.stroke));
      return remove.size === 0 ? g : { ...g, strokes: g.strokes.filter((s) => !remove.has(s)) };
    })
    .filter((g) => g.strokes.length > 0);
  return merge ? { ...state, groups } : commit(state, groups);
}

/**
 * 묶음 하나를 지웁니다(위치 확인 필요 필기의 삭제 등).
 *
 * @param {object} state 상태
 * @param {string} key 묶음 key
 * @returns {object} 새 상태
 */
export function removeGroup(state, key) {
  return commit(state, state.groups.filter((g) => g.key !== key));
}

/**
 * 획이 아닌 속성(반영함, 블록 위치)을 현재와 기록 모두에 적용합니다.
 *
 * @param {object} state 상태
 * @param {string} key 묶음 key
 * @param {object} patch 바꿀 속성
 * @returns {object} 새 상태
 */
export function patchGroup(state, key, patch) {
  const apply = (groups) => groups.map((g) => (g.key === key ? { ...g, ...patch } : g));
  return { groups: apply(state.groups), past: state.past.map(apply), future: state.future.map(apply) };
}

/**
 * 서버가 준 id 를 현재와 기록의 같은 key 묶음에 붙입니다.
 *
 * @param {object} state 상태
 * @param {string} key 묶음 key
 * @param {number} id 서버 필기 id
 * @returns {object} 새 상태
 */
export function assignId(state, key, id) {
  return patchGroup(state, key, { id });
}

/** @returns {object} 되돌린 상태 */
export function undo(state) {
  if (state.past.length === 0) return state;
  return { groups: state.past.at(-1), past: state.past.slice(0, -1), future: [state.groups, ...state.future] };
}

/** @returns {object} 다시 실행한 상태 */
export function redo(state) {
  if (state.future.length === 0) return state;
  return { groups: state.future[0], past: [...state.past, state.groups], future: state.future.slice(1) };
}

/* 서버에 저장되는 내용만 비교용 문자열로 */
export function savedShape(group) {
  return JSON.stringify([group.blockIndex, group.blockHash, group.anchorX, group.anchorY, group.refWidth,
    group.resolved, group.strokes]);
}

/**
 * 마지막 저장 상태와 비교해 보낼 요청을 고릅니다.
 *
 * @param {object[]} groups 현재 묶음
 * @param {Map<string, {id:number, shape:string}>} saved 묶음 key → 저장된 id·내용
 * @returns {{creates: object[], updates: object[], deletes: {key:string, id:number}[]}} 보낼 요청
 */
export function diffForSave(groups, saved) {
  const keys = new Set(groups.map((g) => g.key));
  const creates = groups.filter((g) => !saved.has(g.key));
  const updates = groups.filter((g) => saved.has(g.key) && saved.get(g.key).shape !== savedShape(g));
  const deletes = [...saved.entries()].filter(([key]) => !keys.has(key)).map(([key, v]) => ({ key, id: v.id }));
  return { creates, updates, deletes };
}
