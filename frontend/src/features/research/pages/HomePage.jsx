import { useEffect, useMemo, useState } from "react";
import SearchRounded from "@mui/icons-material/SearchRounded";
import IconButton from "@mui/material/IconButton";
import Tooltip from "@mui/material/Tooltip";
import { Link, useSearchParams } from "react-router-dom";
import { postApi } from "../api/client";
import Pagination from "../components/Pagination";
import PostRow from "../components/PostRow";
import usePageTitle from "../components/usePageTitle";
import { POST_STATUSES } from "../postStatus";

export const PAGE_SIZE = 10;

/**
 * 홈: 글 목록(한 쪽 10개, 넘으면 아래 쪽 번호), 검색, 오른쪽 카테고리, 태그 필터. 상태는 주소(?q, category, tag, page)에 둡니다.
 * 글 목록과 카테고리는 현재 정리 상태로 조회합니다.
 */
export default function HomePage({ status = "done", isIndex = false }) {
  const [params, setParams] = useSearchParams();
  const q = params.get("q") ?? "";
  const category = params.get("category") ?? "";
  const tag = params.get("tag") ?? "";
  const page = Math.max(0, Number.parseInt(params.get("page") ?? "1", 10) - 1 || 0);
  const [categoryList, setCategoryList] = useState({ total: 0, items: [] });
  const [response, setResponse] = useState(null);
  const requestKey = JSON.stringify([status, q, category, tag, page]);
  const result = response?.key === requestKey ? response.data : null;
  const error = response?.key === requestKey ? response.error : null;

  const listTitle = isIndex ? "전체 글" : POST_STATUSES[status].listTitle;
  usePageTitle(tag ? `#${tag}` : q ? `"${q}" 검색` : isIndex ? null : listTitle);

  useEffect(() => {
    let alive = true;
    postApi.categories(status).then((c) => alive && setCategoryList(c ?? { total: 0, items: [] })).catch(() => {});
    return () => { alive = false; };
  }, [status]);

  useEffect(() => {
    let alive = true;
    postApi.list({ status, q, category, tag, page, size: PAGE_SIZE })
      .then((data) => alive && setResponse({ key: requestKey, data }))
      .catch((e) => alive && setResponse({ key: requestKey, error: e.message }));
    return () => { alive = false; };
  }, [status, q, category, tag, page, requestKey]);

  // 글이 없는 카테고리는 목록에서 숨깁니다(지우는 기능 없이 화면만 깔끔하게).
  const subs = useMemo(() => categoryList.items.filter((s) => s.count > 0), [categoryList]);
  const labels = useMemo(() => Object.fromEntries(categoryList.items.map((s) => [s.id, s.label])), [categoryList]);
  const allCount = categoryList.total;

  const update = (next, { keepPage = false } = {}) => {
    const p = new URLSearchParams(params);
    Object.entries(next).forEach(([k, v]) => (v ? p.set(k, v) : p.delete(k)));
    if (!keepPage) p.delete("page");
    setParams(p);
  };
  const goPage = (n) => {
    update({ page: n > 0 ? String(n + 1) : "" }, { keepPage: true });
    window.scrollTo?.(0, 0);
  };

  const totalPages = result ? Math.ceil(result.total / PAGE_SIZE) : 0;

  return (
    <div className="home">
      <div className="home-body">
        <section className="home-list" aria-label="글 목록">
          <div className="list-head">
            <h1 className="list-title">
              {category ? labels[category] ?? category : listTitle}{tag && <> · #{tag}</>}{q && <> · “{q}”</>}
              {result && <em className="list-count">{result.total}</em>}
            </h1>
            {(tag || q) && <button type="button" className="link-btn" onClick={() => update({ tag: "", q: "" })}>필터 해제</button>}
            <Tooltip title="글 검색">
              <IconButton component={Link} to="/research/library/search" aria-label="글 검색"
                sx={{ color: 'var(--accent)', flexShrink: 0 }}>
                <SearchRounded />
              </IconButton>
            </Tooltip>
          </div>

          {error && <p className="state-box" role="alert">{error}</p>}
          {!result && !error && <p className="state-box" role="status">불러오는 중…</p>}
          {result && result.items.length === 0 && <p className="state-box">조건에 맞는 글이 없습니다.</p>}

          {result && result.items.length > 0 && (
            <ol className="post-list">
              {result.items.map((p) => (
                <PostRow key={p.slug} post={p} categoryLabel={labels[p.categoryId]} />
              ))}
            </ol>
          )}

          <Pagination page={page} totalPages={totalPages} onChange={goPage} />
        </section>

        {subs.length > 0 && (
          <aside className="home-side">
            <nav className="category-nav" aria-label="카테고리">
              <p className="side-title">카테고리</p>
              <button type="button" aria-pressed={!category} onClick={() => update({ category: "" })}>
                <span>전체</span><span className="mono">{allCount}</span>
              </button>
              {subs.map((s) => (
                <button type="button" key={s.id} aria-pressed={category === s.id}
                  onClick={() => update({ category: category === s.id ? "" : s.id })}>
                  <span>{s.label}</span><span className="mono">{s.count}</span>
                </button>
              ))}
            </nav>
          </aside>
        )}
      </div>
    </div>
  );
}
