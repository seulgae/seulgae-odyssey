import { Link } from "react-router-dom";
import { formatDaysAgo, formatDotDate } from "./format";

/** 홈 목록의 한 줄: 제목, 요약(두 줄), 카테고리 · 날짜. 정리 중인 글은 "정리 중 · 마지막 수정 n일 전"을 붙입니다. */
export default function PostRow({ post, categoryLabel }) {
  return (
    <li className="post-row">
      <Link to={`/research/${encodeURIComponent(post.slug)}`} className="post-row-link">
        <strong className="post-row-title">{post.title}</strong>
        {post.summary && <span className="post-row-summary">{post.summary}</span>}
        <span className="post-row-meta">
          {categoryLabel && <span className="post-row-cat">{categoryLabel}</span>}
          <time dateTime={post.createdAt}>{formatDotDate(post.createdAt)}</time>
          {post.status === "draft" && (
            <span className="post-row-draft">정리 중 · 마지막 수정 {formatDaysAgo(post.updatedAt)}</span>
          )}
        </span>
      </Link>
    </li>
  );
}
