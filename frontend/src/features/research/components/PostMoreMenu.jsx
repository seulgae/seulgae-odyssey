import { useEffect, useRef, useState } from "react";

/**
 * 글 상세의 "더보기" 도구 묶음: 자주 쓰지 않는 글 도구를 정리·복사·내보내기·삭제로 나눠 접어 둡니다.
 * 닫혀 있어도 안의 버튼은 그대로 살아 있어(hidden), 복사 상태나 티스토리 창이 사라지지 않습니다.
 * 안의 버튼을 누르면 묶음을 닫고, 바깥을 누르거나 Esc 를 눌러도 닫습니다.
 *
 * @author 길태형
 * @version 1.0, 모바일 메뉴 정리
 * @param {{status: React.ReactNode, share: React.ReactNode, danger: React.ReactNode}} props 묶음별 버튼
 */
export default function PostMoreMenu({ status, share, danger }) {
  const [open, setOpen] = useState(false);
  const rootRef = useRef(null);

  useEffect(() => {
    if (!open) return undefined;
    const onKey = (e) => { if (e.key === "Escape") setOpen(false); };
    const onDown = (e) => { if (!rootRef.current?.contains(e.target)) setOpen(false); };
    document.addEventListener("keydown", onKey);
    document.addEventListener("pointerdown", onDown);
    return () => {
      document.removeEventListener("keydown", onKey);
      document.removeEventListener("pointerdown", onDown);
    };
  }, [open]);

  /* 묶음 안의 버튼·링크를 누르면 그 동작은 그대로 하고 묶음만 닫습니다 */
  const closeOnPick = (e) => { if (e.target.closest("button, a")) setOpen(false); };

  return (
    <span className="post-more" ref={rootRef}>
      <button type="button" className="btn btn-ghost btn-sm" aria-expanded={open} aria-controls="post-more-panel"
        onClick={() => setOpen(!open)}>
        더보기
      </button>
      <div id="post-more-panel" className="post-more-panel" role="group" aria-label="글 도구 더보기" hidden={!open} onClick={closeOnPick}>
        <div role="group" aria-label="정리" className="post-more-group">
          <p className="post-more-title" aria-hidden="true">정리</p>
          {status}
        </div>
        <div role="group" aria-label="복사·내보내기" className="post-more-group">
          <p className="post-more-title" aria-hidden="true">복사·내보내기</p>
          {share}
        </div>
        <div className="post-more-group post-more-danger">{danger}</div>
      </div>
    </span>
  );
}
