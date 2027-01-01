import { TOOLS, COLORS, WIDTHS } from './penOptions.js';
import { useEffect, useId, useLayoutEffect, useState } from "react";
import useDraggable from "./useDraggable";

/**
 * 필기 도구: 평소에는 글을 가리지 않는 작은 동그라미 하나(지금 고른 도구·색 표시)로 떠 있고, 누르면 옆에 도구판이 열립니다.
 * 동그라미는 끌어서 어디든 옮길 수 있고 자리는 기억합니다. 도구판: 펜·형광펜·지우개, 색, 굵기, 되돌리기·다시 실행,
 * 손가락으로도 쓰기, 원래 자리로, 필기 끝. 도구판 바깥(본문에 쓰기 시작할 때 포함)을 누르면 다시 접힙니다.
 *
 * @author 길태형
 * @version 1.1, 동그란 필기 버튼과 펼치는 도구판
 */

const TOOL_SHORT = { pen: "펜", highlighter: "형광", eraser: "지움" };

const STATUS_TEXT = { saving: "저장 중…", saved: "저장됨", error: "저장 실패(다음 획을 쓰면 다시 저장)", loading: "불러오는 중…" };

/**
 * 도구를 바꿀 때 그 도구의 색·굵기 목록에 맞춥니다(지우개는 색·굵기를 그대로 둡니다).
 *
 * @param {object} pen 현재 설정
 * @param {string} tool 새 도구
 * @returns {object} 새 설정
 */
function switchTool(pen, tool) {
  if (tool === "eraser" || tool === pen.tool) return { ...pen, tool };
  const colors = COLORS[tool];
  const widths = WIDTHS[tool];
  return {
    ...pen,
    tool,
    color: colors.some((c) => c.value === pen.color) ? pen.color : colors[0].value,
    width: widths[1].value,
  };
}

export default function NoteToolbar({ pen, onChange, notes, onDone }) {
  const kind = pen.tool === "highlighter" ? "highlighter" : "pen";
  const lastInk = pen.tool === "eraser" ? null : kind;
  const { boxRef, pos, handleProps, reset, consumeDrag } = useDraggable("note-toolbar-pos");
  const [open, setOpen] = useState(false);
  const [side, setSide] = useState({ v: "up", h: "end" });
  const panelId = useId();

  // 도구판은 동그라미가 있는 쪽의 반대(화면 안쪽)로 펼친다
  useLayoutEffect(() => {
    if (!open || !boxRef.current) return;
    const r = boxRef.current.getBoundingClientRect();
    const cx = r.left + r.width / 2;
    const cy = r.top + r.height / 2;
    const w = window.innerWidth;
    setSide({ v: cy > window.innerHeight / 2 ? "up" : "down", h: cx < w / 3 ? "start" : cx > (w * 2) / 3 ? "end" : "center" });
  }, [open, pos, boxRef]);

  // 바깥을 누르면(본문에 쓰기 시작할 때 포함) 접는다
  useEffect(() => {
    if (!open) return undefined;
    const close = (e) => { if (!boxRef.current?.contains(e.target)) setOpen(false); };
    const onKey = (e) => { if (e.key === "Escape") setOpen(false); };
    document.addEventListener("pointerdown", close, true);
    document.addEventListener("keydown", onKey);
    return () => {
      document.removeEventListener("pointerdown", close, true);
      document.removeEventListener("keydown", onKey);
    };
  }, [open, boxRef]);

  const toggle = () => {
    if (consumeDrag()) return; // 끌어서 옮긴 직후의 click 은 열고 닫기가 아님
    setOpen((v) => !v);
  };
  const busy = notes.status === "saving" || notes.status === "error" || notes.status === "loading";

  return (
    <div ref={boxRef} className="note-toolbar" role="toolbar" aria-label="필기 도구" data-moved={pos ? "" : undefined}
      data-open={open ? "" : undefined} style={pos ? { left: `${pos.x}px`, top: `${pos.y}px` } : undefined}>
      <button type="button" className={`note-fab is-${pen.tool}`} {...handleProps} onClick={toggle}
        aria-expanded={open} aria-controls={panelId} aria-label="필기 도구 열기"
        title="눌러서 도구 열기 · 끌어서 옮기기" style={{ "--fab": pen.tool === "eraser" ? "var(--ink-2)" : pen.color }}>
        <span aria-hidden="true">{TOOL_SHORT[pen.tool]}</span>
      </button>
      <span className={`note-status${busy ? " is-busy" : " sr-only"}`} role="status">{STATUS_TEXT[notes.status] ?? ""}</span>
      {open && (
        <div id={panelId} className={`note-panel is-${side.v} is-${side.h}`}>
          <div className="note-toolbar-row">
            {TOOLS.map((t) => (
              <button key={t.id} type="button" className="note-tool" aria-pressed={pen.tool === t.id}
                onClick={() => onChange(switchTool(pen, t.id))}>{t.label}</button>
            ))}
            <span className="note-sep" />
            <button type="button" className="note-tool note-icon" onClick={notes.undo} disabled={!notes.canUndo}
              aria-label="되돌리기" title="되돌리기"><span aria-hidden="true">↶</span></button>
            <button type="button" className="note-tool note-icon" onClick={notes.redo} disabled={!notes.canRedo}
              aria-label="다시 실행" title="다시 실행"><span aria-hidden="true">↷</span></button>
          </div>
          {lastInk && (
            <div className="note-toolbar-row">
              {COLORS[lastInk].map((c) => (
                <button key={c.value} type="button" className="note-swatch" aria-pressed={pen.color === c.value}
                  aria-label={`색 ${c.label}`} style={{ "--swatch": c.value }} onClick={() => onChange({ ...pen, color: c.value })} />
              ))}
              <span className="note-sep" />
              {WIDTHS[lastInk].map((w) => (
                <button key={w.value} type="button" className="note-tool note-width" aria-pressed={pen.width === w.value}
                  aria-label={`굵기 ${w.label}`} onClick={() => onChange({ ...pen, width: w.value })}>
                  <span style={{ "--dot": `${Math.min(18, Math.max(3, w.value * (lastInk === "pen" ? 2 : 0.7)))}px` }} />
                </button>
              ))}
            </div>
          )}
          <div className="note-toolbar-row">
            <label className="note-touch">
              <input type="checkbox" checked={pen.allowTouch} onChange={(e) => onChange({ ...pen, allowTouch: e.target.checked })} />
              손가락으로도 쓰기
            </label>
            {pos && <button type="button" className="note-text-btn" onClick={reset}>원래 자리로</button>}
            <button type="button" className="note-tool is-primary" onClick={onDone}>필기 끝</button>
          </div>
        </div>
      )}
    </div>
  );
}
