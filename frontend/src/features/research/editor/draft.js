/**
 * 글쓰기 임시 저장(localStorage). 새 글은 draft:new, 수정 중인 글은 draft:<slug> 에 둡니다.
 * 저장 형태: { slug, title, summary, category(카테고리 이름), tagsText, bodyMd, status(정리 상태), savedAt(ISO 문자열) }
 *
 * @author 길태형
 * @version 1.0, 2단계 태블릿 글쓰기 임시 저장
 */

/** 임시 저장으로 다루는 입력 칸. */
export const DRAFT_FIELDS = ["slug", "title", "summary", "category", "tagsText", "bodyMd", "status"];

/** 글 내용으로 보는 칸(정리 상태는 고르기만 한 것이라 내용으로 치지 않습니다). */
const CONTENT_FIELDS = DRAFT_FIELDS.filter((f) => f !== "status");

/**
 * 글 주소에 맞는 저장 키를 만듭니다.
 *
 * @param {number} memberId 로그인한 회원
 * @param {string|undefined} slug 수정 중인 글 주소(새 글이면 없음)
 * @return {string} 회원과 글 주소에 해당하는 저장 키
 */
export const draftKey = (memberId, slug) => `odyssey:research:draft:${memberId}:${slug ?? "/new"}`;

/**
 * 저장본을 읽습니다.
 *
 * @param {string} key 저장 키
 * @return {object|null} 저장본. 없거나 깨졌으면 null
 */
export function readDraft(key) {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) return null;
    const draft = JSON.parse(raw);
    return draft && typeof draft === "object" ? draft : null;
  } catch {
    return null;
  }
}

/**
 * 입력 칸 값을 지금 시각과 함께 저장합니다.
 *
 * @param {string} key 저장 키
 * @param {object} fields 입력 칸 값
 * @exception 저장소가 꽉 찼거나 막혀 있으면 조용히 건너뜁니다
 */
export function writeDraft(key, fields) {
  try {
    const draft = Object.fromEntries(DRAFT_FIELDS.map((f) => [f, fields[f] ?? ""]));
    localStorage.setItem(key, JSON.stringify({ ...draft, savedAt: new Date().toISOString() }));
  } catch {
    /* 사생활 보호 모드 등으로 저장할 수 없으면 임시 저장만 건너뜁니다. */
  }
}

/**
 * 저장본을 지웁니다.
 *
 * @param {string} key 저장 키
 */
export function clearDraft(key) {
  try {
    localStorage.removeItem(key);
  } catch {
    /* 지울 수 없으면 다음에 복원 여부를 다시 물을 뿐입니다. */
  }
}

/**
 * 저장본과 비교 대상의 입력 칸이 하나라도 다른지 봅니다.
 *
 * @param {object} draft 저장본
 * @param {object} fields 비교할 입력 칸 값
 * @return {boolean} 다르면 true
 */
export function draftDiffers(draft, fields) {
  return DRAFT_FIELDS.some((f) => (draft[f] ?? "") !== (fields[f] ?? ""));
}

/**
 * 저장본에 쓸 만한 내용이 있는지 봅니다(빈 칸뿐이면 묻지 않습니다).
 *
 * @param {object} draft 저장본
 * @return {boolean} 내용이 있으면 true
 */
export function draftHasContent(draft) {
  return CONTENT_FIELDS.some((f) => String(draft[f] ?? "").trim() !== "");
}

/**
 * 글을 연 뒤 복원을 물어볼 저장본을 고릅니다. 묻지 않을 오래된 저장본은 여기서 지웁니다.
 *
 * @param {string} key 저장 키
 * @param {object} loaded 불러온 글의 입력 칸 값(새 글이면 빈 값)
 * @param {string|undefined} updatedAt 글의 마지막 수정 시각(새 글이면 없음)
 * @return {object|null} 새 글은 내용이 있을 때, 수정 글은 글보다 새롭고 내용이 다를 때만 저장본
 */
export function pickDraftToOffer(key, loaded, updatedAt) {
  const draft = readDraft(key);
  if (!draft) return null;
  const savedAt = Date.parse(draft.savedAt ?? "");
  const newer = !updatedAt || (Number.isFinite(savedAt) && savedAt > Date.parse(updatedAt));
  if (newer && draftHasContent(draft) && draftDiffers(draft, loaded)) return draft;
  clearDraft(key);
  return null;
}
