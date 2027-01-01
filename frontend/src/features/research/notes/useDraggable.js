import { useCallback, useEffect, useRef, useState } from "react";

const MARGIN = 8;
/** 이만큼(px) 움직이기 전까지는 끌기가 아니라 누르기로 본다. */
const DRAG_SLOP = 6;

/**
 * 화면 안에 떠 있는 상자를 손잡이로 끌어 옮기게 합니다. 위치는 localStorage 에 남겨 다음에도 그 자리에 엽니다.
 * 위치가 없으면 null 을 돌려주고, 그때는 CSS 의 기본 자리를 씁니다.
 *
 * 손잡이를 조금만 움직였다 떼면 끌기가 아닌 누르기로 보고 자리를 바꾸지 않습니다. 끌기 직후에 따라오는 click 은
 * consumeDrag() 가 true 를 돌려주므로 손잡이가 버튼일 때 그 click 을 무시하면 됩니다.
 *
 * @param {string} storageKey 위치를 저장할 키
 * @returns {{ boxRef: object, pos: {x:number,y:number}|null, handleProps: object, reset: Function, consumeDrag: Function }}
 *
 * @author 길태형
 * @version 1.1, 누르기와 끌기 구분(동그란 필기 버튼)
 */
export default function useDraggable(storageKey) {
  const boxRef = useRef(null);
  const drag = useRef(null);
  const dragged = useRef(false);
  const [pos, setPos] = useState(() => readPos(storageKey));

  const clamp = useCallback((x, y) => {
    const box = boxRef.current;
    const w = box ? box.offsetWidth : 0;
    const h = box ? box.offsetHeight : 0;
    return {
      x: Math.round(Math.min(Math.max(MARGIN, x), Math.max(MARGIN, window.innerWidth - w - MARGIN))),
      y: Math.round(Math.min(Math.max(MARGIN, y), Math.max(MARGIN, window.innerHeight - h - MARGIN))),
    };
  }, []);

  // 화면 크기가 바뀌거나(가로·세로 전환) 막대 크기가 바뀌면 화면 밖으로 나가지 않게 당겨 넣는다
  useEffect(() => {
    if (!pos) return undefined;
    const fit = () => setPos((p) => (p ? clamp(p.x, p.y) : p));
    fit();
    window.addEventListener("resize", fit);
    return () => window.removeEventListener("resize", fit);
  }, [pos === null, clamp]); // eslint-disable-line react-hooks/exhaustive-deps

  const onPointerDown = (e) => {
    if (e.button !== undefined && e.button !== 0) return;
    const rect = boxRef.current?.getBoundingClientRect();
    if (!rect) return;
    e.preventDefault();
    e.stopPropagation();
    e.currentTarget.setPointerCapture?.(e.pointerId);
    drag.current = { id: e.pointerId, dx: e.clientX - rect.left, dy: e.clientY - rect.top, sx: e.clientX, sy: e.clientY, moving: false };
    dragged.current = false;
  };
  const onPointerMove = (e) => {
    const d = drag.current;
    if (!d || d.id !== e.pointerId) return;
    e.preventDefault();
    e.stopPropagation();
    if (!d.moving && Math.hypot(e.clientX - d.sx, e.clientY - d.sy) < DRAG_SLOP) return;
    d.moving = true;
    setPos(clamp(e.clientX - d.dx, e.clientY - d.dy));
  };
  const end = (e) => {
    const d = drag.current;
    if (!d || d.id !== e.pointerId) return;
    drag.current = null;
    if (!d.moving) return;
    dragged.current = true;
    setPos((p) => {
      if (p) writePos(storageKey, p);
      return p;
    });
  };
  const reset = () => {
    try { localStorage.removeItem(storageKey); } catch { /* 저장소를 못 쓰는 환경 */ }
    setPos(null);
  };

  const consumeDrag = () => {
    const was = dragged.current;
    dragged.current = false;
    return was;
  };

  const handleProps = { onPointerDown, onPointerMove, onPointerUp: end, onPointerCancel: end };
  return { boxRef, pos, handleProps, reset, consumeDrag };
}

function readPos(key) {
  try {
    const v = JSON.parse(localStorage.getItem(key) ?? "null");
    return v && Number.isFinite(v.x) && Number.isFinite(v.y) ? { x: v.x, y: v.y } : null;
  } catch {
    return null;
  }
}

function writePos(key, p) {
  try { localStorage.setItem(key, JSON.stringify(p)); } catch { /* 저장소를 못 쓰는 환경 */ }
}
