import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { postApi } from "../api/client";
import { formatDotDate } from "./format";
import { postListPath } from "../postStatus";

const LIMIT = 5;

/** 글 아래 "'카테고리' 카테고리의 다른 글": 같은 정리 상태·같은 카테고리 최근 글 5개(지금 글 제외). 없으면 그리지 않습니다. */
export default function RelatedPosts({ slug, categoryId, categoryLabel, status = "done" }) {
  const [items, setItems] = useState([]);

  useEffect(() => {
    let alive = true;
    postApi.list({ status, category: categoryId, page: 0, size: LIMIT + 1 })
      .then((res) => alive && setItems((res?.items ?? []).filter((p) => p.slug !== slug).slice(0, LIMIT)))
      .catch(() => alive && setItems([]));
    return () => { alive = false; };
  }, [slug, categoryId, status]);

  if (!items.length) return null;
  return (
    <section className="related" aria-label="같은 카테고리의 다른 글">
      <h2 className="related-title">
        <Link to={`${postListPath(status)}?category=${encodeURIComponent(categoryId)}`}>'{categoryLabel ?? categoryId}'</Link> 카테고리의 다른 글
      </h2>
      <ul className="related-list">
        {items.map((p) => (
          <li key={p.slug}>
            <Link to={`/research/${encodeURIComponent(p.slug)}`}>
              <span className="related-name">{p.title}</span>
              <time className="mono" dateTime={p.createdAt}>{formatDotDate(p.createdAt)}</time>
            </Link>
          </li>
        ))}
      </ul>
    </section>
  );
}
