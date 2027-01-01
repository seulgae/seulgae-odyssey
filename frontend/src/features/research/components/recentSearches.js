/**
 * 최근 검색어(localStorage). 최근 것이 앞, 같은 말은 하나만, 최대 10개.
 * "recentSearches.off" 가 "1" 이면 저장하지 않습니다(목록은 그대로 둡니다).
 *
 * @author 길태형
 * @version 1.0, 모바일 검색 화면
 */
const KEY = "recentSearches";
const OFF_KEY = "recentSearches.off";
const MAX = 10;

function read(key) {
  try { return localStorage.getItem(key); } catch { return null; }
}

function write(key, value) {
  try { localStorage.setItem(key, value); } catch { /* 저장 못 해도 검색은 된다 */ }
}

/** @returns {string[]} 최근 검색어 */
export function loadRecent() {
  try {
    const list = JSON.parse(read(KEY) ?? "[]");
    return Array.isArray(list) ? list.filter((v) => typeof v === "string") : [];
  } catch {
    return [];
  }
}

/** @param {string[]} list 저장할 목록 */
export function saveRecent(list) {
  write(KEY, JSON.stringify(list.slice(0, MAX)));
}

/** 검색어를 맨 앞에 넣은 새 목록을 저장하고 돌려줍니다(꺼져 있으면 그대로). */
export function addRecent(term) {
  const list = loadRecent();
  if (isRecentOff()) return list;
  const next = [term, ...list.filter((v) => v !== term)].slice(0, MAX);
  saveRecent(next);
  return next;
}

/** @returns {boolean} 최근 검색어 저장이 꺼져 있는지 */
export function isRecentOff() {
  return read(OFF_KEY) === "1";
}

/** @param {boolean} off 끌지 여부 */
export function setRecentOff(off) {
  write(OFF_KEY, off ? "1" : "0");
}
