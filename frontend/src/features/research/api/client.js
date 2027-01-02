import { apiGet, apiPost, apiPut, apiPatch, apiDelete, apiRequest } from '../../../api/client.js';
import { fetchMe } from '../../../api/odyssey.js';
import {
  connectionFailed, localResearchActive, offlineAccount, prepareShell, readSnapshot,
  serializedWork, showLocalResearch, writeSnapshot,
} from '../../../offline/storage.js';

const api = { get: apiGet, post: apiPost, put: apiPut, patch: apiPatch, delete: apiDelete };

/** 목록 조회 주소를 만듭니다. 빈 값과 서버 기본 상태(done)는 뺍니다. */
export function postsPath({ status, category, tag, q, page = 0, size = 20 } = {}) {
  const params = new URLSearchParams();
  if (status && status !== "done") params.set("status", status);
  if (category) params.set("category", category);
  if (tag) params.set("tag", tag);
  if (q) params.set("q", q);
  params.set("page", String(page));
  params.set("size", String(size));
  return `/api/v1/research/lab/posts?${params}`;
}

const enc = encodeURIComponent;

/** 엔드포인트별 호출 함수 모음. */
const serverPost = {
  list: (opts) => api.get(postsPath(opts)),
  get: (slug) => api.get(`/api/v1/research/lab/posts/${enc(slug)}`),
  create: (body) => api.post("/api/v1/research/lab/posts", body),
  update: (slug, body) => api.put(`/api/v1/research/lab/posts/${enc(slug)}`, body),
  remove: (slug) => api.delete(`/api/v1/research/lab/posts/${enc(slug)}`),
  setStatus: (slug, status) => api.patch(`/api/v1/research/lab/posts/${enc(slug)}/status`, { status }),
  categories: (status) => api.get(status && status !== "done" ? `/api/v1/research/lab/categories?status=${enc(status)}` : "/api/v1/research/lab/categories"),
};

/** 글 위 손글씨 필기(획 묶음) API. */
const notesPath = (slug) => `/api/v1/research/lab/posts/${enc(slug)}/notes`;
const serverNote = {
  list: (slug) => api.get(notesPath(slug)),
  create: (slug, body) => apiRequest('POST', notesPath(slug), { body, keepalive: true }),
  update: (slug, id, body) => apiRequest('PATCH', `${notesPath(slug)}/${id}`, { body, keepalive: true }),
  remove: (slug, id) => apiRequest('DELETE', `${notesPath(slug)}/${id}`, { keepalive: true }),
};

const localOnly = () => new Error('오프라인에서는 기기에 저장한 기존 글만 수정할 수 있습니다.');
const savedEntry = (snapshot, slug) => {
  if (Object.hasOwn(snapshot.posts, slug)) return snapshot.posts[slug];
  throw new Error('이 글은 기기에 저장되어 있지 않습니다.');
};
const currentPost = ({ post, edit }) => edit ? {
  ...post, ...edit, categoryLabel: edit.categoryName,
  categoryId: edit.categoryName === post.categoryLabel ? post.categoryId : edit.categoryName || null,
} : post;
const currentNotes = (entry) => entry.localNotes ?? entry.notes;

async function researchRequest(remote, local) {
  const member = offlineAccount();
  if (!member) return remote();
  if (!localResearchActive()) {
    try {
      return await remote();
    } catch (error) {
      if (!connectionFailed(error)) throw error;
    }
  }
  const snapshot = await readSnapshot(member.memberId);
  if (offlineAccount() !== member) throw new Error('로그인 계정이 바뀌었습니다.');
  if (!snapshot) throw new Error('서버에 연결할 수 없습니다. 온라인일 때 글을 기기에 저장해 주세요.');
  showLocalResearch(true);
  return local(snapshot);
}

async function saveLocal(slug, mutate) {
  const member = offlineAccount();
  return serializedWork(async () => {
    if (offlineAccount() !== member) throw new Error('로그인 계정이 바뀌었습니다.');
    const snapshot = await readSnapshot(member.memberId);
    const result = mutate(savedEntry(snapshot, slug));
    await writeSnapshot(snapshot);
    return result;
  });
}

function filteredPosts(snapshot, { status = 'done', category, tag, q } = {}) {
  const query = q?.trim().toLowerCase();
  return Object.values(snapshot.posts).map(currentPost).filter((post) =>
    (status === 'all' || post.status === status) &&
    (!category || post.categoryId === category) &&
    (!tag || post.tags.includes(tag)) &&
    (!query || [post.title, post.summary, post.bodyMd].join(' ').toLowerCase().includes(query)));
}

function localCategories(snapshot, status) {
  const posts = filteredPosts(snapshot, { status });
  const items = new Map();
  for (const { categoryId: id, categoryLabel: label } of posts) {
    if (!id) continue;
    const item = items.get(id) ?? { id, label, count: 0 };
    item.count += 1;
    items.set(id, item);
  }
  return { total: posts.length, items: [...items.values()].sort((a, b) => a.label.localeCompare(b.label, 'ko')) };
}

function postFields(post) {
  const { slug, title, summary, bodyMd, tags, status } = post;
  return { slug, title, summary, categoryName: post.categoryLabel ?? '', tags, bodyMd, status };
}

export const postApi = {
  list: (opts = {}) => researchRequest(() => serverPost.list(opts), (snapshot) => {
    const { page = 0, size = 20 } = opts;
    const posts = filteredPosts(snapshot, opts);
    return { items: posts.slice(page * size, (page + 1) * size), total: posts.length };
  }),
  categories: (status) => researchRequest(() => serverPost.categories(status), (snapshot) => localCategories(snapshot, status)),
  get: (slug) => researchRequest(() => serverPost.get(slug), (snapshot) => currentPost(savedEntry(snapshot, slug))),
  update: (slug, body) => researchRequest(() => serverPost.update(slug, body), () => saveLocal(slug, (entry) => {
    entry.edit = body;
    return currentPost(entry);
  })),
  setStatus: (slug, status) => researchRequest(() => serverPost.setStatus(slug, status), () => saveLocal(slug, (entry) => {
    entry.edit = { ...postFields(currentPost(entry)), status };
    return currentPost(entry);
  })),
  create: (body) => researchRequest(() => serverPost.create(body), () => { throw localOnly(); }),
  remove: (slug) => researchRequest(() => serverPost.remove(slug), () => { throw localOnly(); }),
};

export const noteApi = {
  list: (slug) => researchRequest(() => serverNote.list(slug), (snapshot) => currentNotes(savedEntry(snapshot, slug))),
  create: (slug, body) => researchRequest(() => serverNote.create(slug, body), () => saveLocal(slug, (entry) => {
    const { anchor, ...fields } = body;
    const note = { ...anchor, ...fields, id: crypto.randomUUID(), resolved: false };
    entry.localNotes = [...currentNotes(entry), note];
    return note;
  })),
  update: (slug, id, body) => researchRequest(() => serverNote.update(slug, id, body), () => saveLocal(slug, (entry) => {
    const { anchor, ...fields } = body;
    entry.localNotes = currentNotes(entry).map((note) => note.id === id ? { ...note, ...anchor, ...fields } : note);
  })),
  remove: (slug, id) => researchRequest(() => serverNote.remove(slug, id), () => saveLocal(slug, (entry) => {
    entry.localNotes = currentNotes(entry).filter((note) => note.id !== id);
  })),
};

export async function researchAccess() {
  return researchRequest(async () => {
    await api.get('/api/v1/research/lab/access');
    const snapshot = await readSnapshot();
    if (snapshot && Object.values(snapshot.posts).some(hasChanges)) showLocalResearch(true);
    return true;
  }, () => true);
}

const hasChanges = (entry) => Boolean(entry.edit || entry.localNotes);
export function offlineInfo(snapshot) {
  const entries = Object.values(snapshot?.posts ?? {});
  return { count: entries.length, pending: entries.filter(hasChanges).length };
}

async function confirmAccount(member) {
  if ((await fetchMe({ signal: AbortSignal.timeout(8000) })).memberId !== member?.memberId || offlineAccount() !== member) {
    throw new Error('글을 저장한 계정으로 다시 로그인해 주세요.');
  }
}

async function download(member) {
  const posts = {};
  const size = 50;
  let page = 0;
  let response;
  do {
    response = await serverPost.list({ status: 'all', page, size });
    // Limit concurrent requests while pulling all pages and their associated notes.
    for (const { slug } of response.items) {
      const [post, notes] = await Promise.all([serverPost.get(slug), serverNote.list(slug)]);
      Object.defineProperty(posts, slug, { value: { post, notes }, enumerable: true });
    }
    page += 1;
  } while (response.items.length && response.total > page * size);
  await confirmAccount(member);
  const snapshot = { member, posts };
  await writeSnapshot(snapshot);
  return offlineInfo(snapshot);
}

export function downloadResearch({ onlyIfMissing = false } = {}) {
  return serializedWork(async () => {
    const member = offlineAccount();
    await confirmAccount(member);
    const saved = await readSnapshot();
    if (onlyIfMissing && saved) return offlineInfo(saved);
    if (offlineInfo(saved).pending) throw new Error('기기의 변경 내용을 먼저 서버에 반영해 주세요.');
    await prepareShell();
    const info = await download(member);
    showLocalResearch(false);
    return info;
  });
}

function noteFields(note) {
  const { blockIndex, blockHash, anchorX, anchorY, refWidth, resolved, strokes } = note;
  return { anchor: { blockIndex, blockHash, anchorX, anchorY, refWidth }, resolved, strokes };
}

function noteSignature(note) {
  const fields = noteFields(note);
  // Match the server's stored stroke precision when checking whether a retry is needed.
  const round = (value, scale) => Math.sign(value) * Math.round(Math.abs(value) * scale) / scale;
  const strokes = note.strokes.map((stroke) => stroke.map(([x, y, pressure = 0.5]) =>
    [round(x, 10), round(y, 10), round(pressure, 100)]));
  return JSON.stringify([{ ...fields, strokes }, note.tool, note.color, note.width]);
}

function notesMatch(first, second) {
  return JSON.stringify(first.map(noteSignature).sort()) === JSON.stringify(second.map(noteSignature).sort());
}

function noteChanges(entry) {
  const baseline = new Map(entry.notes.map((note) => [note.id, note]));
  const local = new Map(entry.localNotes.map((note) => [note.id, note]));
  const versions = Object.fromEntries(entry.notes.map(({ id, updatedAt }) => [id, updatedAt]));
  const deletes = entry.notes.filter(({ id }) => !local.has(id)).map(({ id }) => id);
  const updates = {};
  const creates = [];
  for (const [id, note] of local) {
    const fields = noteFields(note);
    if (!baseline.has(id)) {
      const { resolved, ...data } = fields;
      creates.push({ resolved, note: { ...data, tool: note.tool, color: note.color, width: note.width } });
    } else if (noteSignature(note) !== noteSignature(baseline.get(id))) {
      updates[id] = fields;
    }
  }
  return { versions, deletes, updates, creates };
}

async function uploadChanges(slug, entry, memberId) {
  const [remotePost, remoteNotes] = await Promise.all([serverPost.get(slug), serverNote.list(slug)]);
  // A prior response may have been lost after the server committed the same change.
  const signature = (post) => JSON.stringify({
    ...postFields(post),
    categoryName: (post.categoryLabel ?? '').trim().replace(/\s+/g, ' ').toLowerCase(),
  });
  const post = entry.edit && signature(remotePost) !== signature(currentPost(entry)) ? entry.edit : null;
  const notes = entry.localNotes && !notesMatch(remoteNotes, entry.localNotes) ? noteChanges(entry) : null;
  if (post || notes) {
    await api.post(`/api/v1/research/lab/posts/${enc(slug)}/offline`, { memberId, postVersion: entry.post.updatedAt, post, notes });
    return { post: await serverPost.get(slug), notes: await serverNote.list(slug) };
  }
  return { post: remotePost, notes: remoteNotes };
}

export function uploadResearch() {
  return serializedWork(async () => {
    const member = offlineAccount();
    await confirmAccount(member);
    const snapshot = await readSnapshot(member.memberId);
    const conflicts = [];
    for (const [slug, entry] of Object.entries(snapshot.posts)) {
      if (!hasChanges(entry)) continue;
      try {
        await confirmAccount(member);
        snapshot.posts[slug] = await uploadChanges(slug, entry, member.memberId);
        await writeSnapshot(snapshot);
      } catch (error) {
        if (error.status !== 409 && error.status !== 404) throw error;
        conflicts.push(currentPost(entry).title);
      }
    }
    if (conflicts.length) return conflicts;
    showLocalResearch(false);
    return conflicts;
  });
}
