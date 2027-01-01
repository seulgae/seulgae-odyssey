import { useState } from "react";
import { Link } from "react-router-dom";
import NoteSurface from "./NoteSurface";
import NoteToolbar from "./NoteToolbar";
import { DEFAULT_PEN } from "./penOptions.js";
import useNotes from "./useNotes";

/** 펜 설정은 다음 방문에도 이어 쓰도록 기기에 남깁니다(필기 내용이 아니라 도구 설정만). */
const PEN_KEY = "odyssey:research:note-pen";

function loadPen() {
  try {
    return { ...DEFAULT_PEN, ...JSON.parse(localStorage.getItem(PEN_KEY) ?? "{}") };
  } catch {
    return DEFAULT_PEN;
  }
}

/**
 * 글 상세의 필기 기능 묶음: 머리말 단추(필기, 필기 보이기/숨기기), 본문을 감싸는 필기 층, 도구 막대.
 * 반영함 표시한 필기는 기본으로 숨기고 단추로 보입니다.
 *
 * @author 길태형
 * @version 1.0, 손글씨 필기 추가
 * @param {object} post 글 상세
 * @returns {{controls: JSX.Element, wrap: (children: JSX.Element) => JSX.Element, toolbar: JSX.Element|null, noting: boolean}} 화면 조각
 */
export default function usePostNotes(post) {
  const notes = useNotes(post?.slug, Boolean(post));
  const [noting, setNoting] = useState(false);
  const [visible, setVisible] = useState(true);
  const [showResolved, setShowResolved] = useState(false);
  const [pen, setPen] = useState(loadPen);

  const changePen = (next) => {
    setPen(next);
    try { localStorage.setItem(PEN_KEY, JSON.stringify(next)); } catch { /* 저장 못 해도 이번 화면에서는 씁니다 */ }
  };

  const start = () => { setNoting(true); setVisible(true); };
  const done = () => { setNoting(false); notes.flush(); };
  const resolvedCount = notes.groups.filter((g) => g.resolved).length;
  const hasNotes = notes.groups.length > 0;

  const controls = (
    <>
      <button type="button" className="btn btn-ghost btn-sm note-switch" aria-pressed={noting}
        disabled={!notes.ready} onClick={noting ? done : start}>
        {noting ? "필기 끝" : "필기"}
      </button>
      {notes.status === "load-error" && (
        <button type="button" className="btn btn-ghost btn-sm" onClick={notes.reload}>필기 다시 불러오기</button>
      )}
      {notes.status === "error" && !noting && (
        <button type="button" className="btn btn-ghost btn-sm" onClick={notes.flush}>필기 다시 저장</button>
      )}
      {hasNotes && !noting && (
        <button type="button" className="btn btn-ghost btn-sm note-switch" aria-pressed={!visible} onClick={() => setVisible(!visible)}>
          {visible ? "필기 숨기기" : "필기 보이기"}
        </button>
      )}
      {hasNotes && !noting && (
        <Link className="btn btn-ghost btn-sm note-switch" to={`/research/library/write/${encodeURIComponent(post.slug)}?notes=1`}>필기 보며 수정</Link>
      )}
      {resolvedCount > 0 && visible && (
        <button type="button" className="btn btn-ghost btn-sm note-switch" aria-pressed={showResolved}
          onClick={() => setShowResolved(!showResolved)}>
          {showResolved ? "반영한 필기 숨기기" : `반영한 필기 보기(${resolvedCount})`}
        </button>
      )}
    </>
  );

  const wrap = (children) => (
    <NoteSurface notes={notes} mode={noting ? "draw" : "read"} visible={visible} showResolved={showResolved}
      pen={pen} contentKey={post?.bodyMd}>
      {children}
    </NoteSurface>
  );

  const toolbar = noting ? <NoteToolbar pen={pen} onChange={changePen} notes={notes} onDone={done} /> : null;

  return { controls, wrap, toolbar, noting };
}
