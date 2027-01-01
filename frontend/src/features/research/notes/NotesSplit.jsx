import { useEffect, useState } from "react";
import { postApi } from "../api/client";
import MarkdownView from "../components/MarkdownView";
import NoteSurface from "./NoteSurface";
import useNotes from "./useNotes";

/**
 * 필기 보며 수정의 왼쪽 칸: 마지막으로 저장한 글과 그 위 필기(쓰기 불가). 묶음마다 "반영함"을 누를 수 있고,
 * 반영한 필기는 기본으로 숨깁니다.
 *
 * @author 길태형
 * @version 1.0, 손글씨 필기 추가
 * @param {string} props.slug 글 주소
 */
export function NoteReviewPane({ slug }) {
  const [body, setBody] = useState(null);
  const [failed, setFailed] = useState(false);
  const [showResolved, setShowResolved] = useState(false);
  const notes = useNotes(slug, true);

  useEffect(() => {
    let alive = true;
    postApi.get(slug).then((p) => alive && setBody(p.bodyMd ?? "")).catch(() => alive && setFailed(true));
    return () => { alive = false; };
  }, [slug]);

  const total = notes.groups.length;
  const resolved = notes.groups.filter((g) => g.resolved).length;

  return (
    <section className="note-review" aria-label="필기 보며 수정">
      <div className="note-review-head">
        <span>필기 {total - resolved}개 남음{resolved > 0 ? ` · 반영함 ${resolved}개` : ""}</span>
        {resolved > 0 && (
          <button type="button" className="note-chip" aria-pressed={showResolved} onClick={() => setShowResolved(!showResolved)}>
            {showResolved ? "반영한 필기 숨기기" : "반영한 필기 보기"}
          </button>
        )}
      </div>
      {failed && <p role="alert">저장된 글을 불러오지 못했습니다.</p>}
      {body === null && !failed && <p role="status">불러오는 중…</p>}
      {body !== null && (
        <NoteSurface notes={notes} mode="review" showResolved={showResolved} contentKey={body}>
          <MarkdownView source={body} anchors />
        </NoteSurface>
      )}
    </section>
  );
}

/**
 * 글 수정 화면을 "필기 보며 수정"으로 나눕니다. 넓은 화면(1024px 이상)은 왼쪽 필기 글·오른쪽 편집기,
 * 좁은 화면은 위의 필기/글 탭으로 바꿔 봅니다. 꺼져 있으면 children 만 그립니다.
 *
 * @author 길태형
 * @version 1.0, 손글씨 필기 추가
 * @param {boolean} props.enabled 켜짐
 * @param {string} props.slug 글 주소
 */
export default function NotesSplit({ enabled, slug, children }) {
  const [side, setSide] = useState("notes");
  if (!enabled) return children;
  return (
    <div className="note-split">
      <div className="note-split-tabs" role="tablist" aria-label="필기 보며 수정 화면">
        <button type="button" role="tab" aria-selected={side === "notes"} onClick={() => setSide("notes")}>필기</button>
        <button type="button" role="tab" aria-selected={side === "write"} onClick={() => setSide("write")}>글</button>
      </div>
      <div className={`note-split-side${side === "notes" ? "" : " is-hidden-narrow"}`}>
        <NoteReviewPane slug={slug} />
      </div>
      <div className={`note-split-main${side === "write" ? "" : " is-hidden-narrow"}`}>
        {children}
      </div>
    </div>
  );
}
