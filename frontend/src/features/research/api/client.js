import { apiGet, apiPost, apiPut, apiPatch, apiDelete, apiRequest } from '../../../api/client.js';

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
export const postApi = {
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
export const noteApi = {
  list: (slug) => api.get(notesPath(slug)),
  create: (slug, body) => apiRequest('POST', notesPath(slug), { body, keepalive: true }),
  update: (slug, id, body) => apiRequest('PATCH', `${notesPath(slug)}/${id}`, { body, keepalive: true }),
  remove: (slug, id) => apiRequest('DELETE', `${notesPath(slug)}/${id}`, { keepalive: true }),
};
