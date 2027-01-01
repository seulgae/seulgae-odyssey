import { useEffect, useMemo, useRef, useState } from "react";
import { Link, useLocation, useNavigate, useParams } from "react-router-dom";
import { postApi } from "../api/client";
import MarkdownView from "../components/MarkdownView";
import Toc from "../components/Toc";
import { extractHeadings } from "../components/headings";
import { formatDotDate } from "../components/format";
import usePageTitle from "../components/usePageTitle";
import ReviewPromptButton from "../components/ReviewPromptButton";
import RelatedPosts from "../components/RelatedPosts";
import TistoryExportButton from "../components/TistoryExportButton";
import PostMoreMenu from "../components/PostMoreMenu";
import NotFoundPage from "./NotFoundPage";
import usePostNotes from "../notes/usePostNotes";
import QuestionGenerator from "../study/QuestionGenerator";
import { POST_STATUSES, postListPath } from "../postStatus";
import "../styles/print.css";

/** 위쪽 얇은 읽기 진행 막대(스크롤 위치만 보여 주고 저장하지 않습니다). */
function ReadingProgress() {
  const [ratio, setRatio] = useState(0);
  useEffect(() => {
    const onScroll = () => {
      const max = document.documentElement.scrollHeight - window.innerHeight;
      setRatio(max > 0 ? Math.min(1, window.scrollY / max) : 0);
    };
    onScroll();
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => window.removeEventListener("scroll", onScroll);
  }, []);
  return <div className="reading-progress" aria-hidden="true" style={{ transform: `scaleX(${ratio})` }} />;
}

/* 학습실 근거 링크(#block-n): 그 본문 블록으로 이동해 2초 동안 표시합니다 */
function flashBlock(index) {
  const el = document.querySelector(`[data-block-index="${index}"]`);
  if (!el) return undefined;
  el.scrollIntoView?.({ block: "center" });
  el.classList.add("is-flash");
  const timer = setTimeout(() => el.classList.remove("is-flash"), 2000);
  return () => clearTimeout(timer);
}

/** 글 상세: 위에서 아래로 스크롤하며 읽는 본문, 오른쪽 목차, 태그, 같은 카테고리 다른 글. */
export default function PostPage() {
  const { slug } = useParams();
  const { hash, search } = useLocation();
  const navigate = useNavigate();
  const [post, setPost] = useState(null);
  const [status, setStatus] = useState("loading");
  const [changingStatus, setChangingStatus] = useState(false);
  // 문제 만들기 창. 학습실에서 ?quiz=1 로 오면 열린 채로 시작합니다.
  const [quizOpen, setQuizOpen] = useState(() => new URLSearchParams(search).get("quiz") === "1");
  const articleRef = useRef(null);

  usePageTitle(post?.title ?? null);
  const notes = usePostNotes(post);

  useEffect(() => {
    let alive = true;
    postApi.get(slug)
      .then((data) => { if (alive) { setPost(data); setStatus("ready"); } })
      .catch((e) => alive && setStatus(e.status === 404 ? "missing" : "error"));
    return () => { alive = false; };
  }, [slug]);

  // 본문이 그려진 뒤 주소의 #앵커로, 없으면 맨 위로 이동합니다.
  useEffect(() => {
    if (status !== "ready") return;
    const block = /^#block-(\d+)$/.exec(hash ?? "");
    if (block) return flashBlock(block[1]);
    if (hash) document.getElementById(decodeURIComponent(hash.slice(1)))?.scrollIntoView?.();
    else window.scrollTo?.(0, 0);
    return undefined;
  }, [status, hash, slug]);

  const headings = useMemo(() => (post ? extractHeadings(post.bodyMd ?? "") : []), [post]);

  /* 정리 상태만 바꿉니다(수정 시각은 그대로). 실패하면 알리고 화면은 그대로 둡니다. */
  const changeStatus = async (next) => {
    setChangingStatus(true);
    try {
      const updated = await postApi.setStatus(slug, next);
      setPost(updated);
    } catch (e) {
      window.alert(e.message);
    } finally {
      setChangingStatus(false);
    }
  };

  const remove = async () => {
    if (!window.confirm("이 글을 삭제할까요? 목록과 상세에서 사라집니다.")) return;
    await postApi.remove(slug);
    navigate("/research");
  };

  if (status === "missing") return <NotFoundPage />;
  if (status === "error") return <p className="state-box" role="alert">글을 불러오지 못했습니다.</p>;
  if (status === "loading" || !post) return <p className="state-box" role="status">불러오는 중…</p>;
  const label = post.categoryLabel ?? null;
  const postStatus = post.status ?? "done";
  const listPath = postListPath(postStatus);

  return (
    <>
      <ReadingProgress />
      <div className="post-layout">
        <article ref={articleRef} className={`post${notes.noting ? " is-noting" : ""}`}>
          <header className="post-head">
            {post.categoryId && (
              <p className="post-cat">
                <Link to={`${listPath}?category=${encodeURIComponent(post.categoryId)}`}>{label ?? post.categoryId}</Link>
              </p>
            )}
            {postStatus !== "done" && <p className="status-badge">{POST_STATUSES[postStatus]?.label}</p>}
            <h1>{post.title}</h1>
            <div className="post-meta">
              <time dateTime={post.createdAt}>{formatDotDate(post.createdAt)}</time>
              {/* 자주 쓰는 필기·문제 만들기·수정만 바로 보이고, 나머지는 더보기에 묶습니다 */}
              <span className="post-tools">
                {notes.controls}
                <button type="button" className="btn btn-ghost btn-sm" onClick={() => setQuizOpen(true)}>문제 만들기</button>
                <Link className="btn btn-ghost btn-sm" to={`/research/library/write/${encodeURIComponent(post.slug)}`}>수정</Link>
                <PostMoreMenu
                  status={Object.entries(POST_STATUSES).filter(([value]) => value !== postStatus).map(([value, { action }]) => (
                    <button key={value} type="button" className="btn btn-ghost btn-sm"
                      disabled={changingStatus} onClick={() => changeStatus(value)}>
                      {action}
                    </button>
                  ))}
                  share={(
                    <>
                      <ReviewPromptButton post={post} />
                      <TistoryExportButton post={post} categoryLabel={label} />
                      {navigator.userAgent.endsWith(" OdysseyAndroid")
                        ? <a className="btn btn-ghost btn-sm" href="/research/library/print">인쇄</a>
                        : <button type="button" className="btn btn-ghost btn-sm" onClick={() => window.print()}>인쇄</button>}
                    </>
                  )}
                  danger={<button type="button" className="btn btn-ghost btn-sm danger" onClick={remove}>삭제</button>}
                />
              </span>
            </div>
          </header>

          {headings.length > 0 && (
            <details className="toc-mobile">
              <summary>목차</summary>
              <Toc headings={headings} />
            </details>
          )}

          {notes.wrap(<MarkdownView source={post.bodyMd ?? ""} anchors />)}

          {post.tags?.length > 0 && (
            <section className="tag-box" aria-label="태그">
              <h2 className="tag-box-title">태그</h2>
              <ul className="tag-chips">
                {post.tags.map((t) => <li key={t}><Link className="tag-chip" to={`${listPath}?tag=${encodeURIComponent(t)}`}>{t}</Link></li>)}
              </ul>
            </section>
          )}

          {post.categoryId && <RelatedPosts slug={post.slug} categoryId={post.categoryId} categoryLabel={label} status={post.status} />}
        </article>
        <aside className="post-aside"><Toc headings={headings} /></aside>
      </div>
      {notes.toolbar}
      {quizOpen && <QuestionGenerator post={post} bodyRoot={() => articleRef.current} onClose={() => setQuizOpen(false)} />}
    </>
  );
}
