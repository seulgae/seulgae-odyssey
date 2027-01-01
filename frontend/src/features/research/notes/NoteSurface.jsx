import { useCallback, useEffect, useLayoutEffect, useMemo, useRef, useState } from "react";
import { boundsOf, collectBlocks, estimateShift, findBlockAt, layoutNote, resolveBlock, toAnchor, toLocal, toScreen } from "./geometry";
import { appendPoint, centerlinePath, hitStroke, normalizePressure, outlinePath, shouldDraw } from "./strokes";
import "./notes.css";

/** 같은 블록에 이 시간(ms) 안에 이어 쓴 획은 한 묶음으로 저장합니다. */
const GROUP_GAP_MS = 3000;

/** 지우개가 닿는 거리(px). */
const ERASER_RADIUS = 12;

/**
 * 묶음 하나의 획을 SVG 로 그립니다. 펜은 필압 윤곽을 채우고, 형광펜은 반투명 굵은 선입니다.
 *
 * @author 길태형
 * @version 1.0, 손글씨 필기 추가
 */
function NoteGroup({ group, layout }) {
  const width = group.width * layout.scale;
  const className = `note-group${layout.stale ? " is-stale" : ""}${group.resolved ? " is-resolved" : ""}`;
  return (
    <g className={className} data-note-key={group.key}>
      {group.strokes.map((stroke, i) => {
        const pts = toScreen(layout, stroke);
        return group.tool === "highlighter"
          ? <path key={i} className="note-highlight" d={centerlinePath(pts)} stroke={group.color} strokeWidth={width} />
          : <path key={i} className="note-ink" d={outlinePath(pts, width)} fill={group.color} />;
      })}
    </g>
  );
}

/**
 * 본문 위 필기 층. 본문(children)을 감싸고 그 위에 필기를 그립니다.
 * - read: 필기만 보여 줍니다(누르면 아래 본문이 눌림).
 * - draw: 펜(설정에 따라 손가락)으로 쓰고 지웁니다. 손가락·손바닥 터치는 평소처럼 스크롤합니다.
 * - review: 묶음마다 "반영함" 단추를 보여 줍니다(글 수정 화면의 필기 보며 수정).
 * 글이 바뀌어 블록 글자가 달라진 필기는 흐리게 그리고 "위치 확인 필요" 표시를 붙입니다.
 *
 * @author 길태형
 * @version 1.0, 손글씨 필기 추가
 * @param {object} props.notes useNotes 결과
 * @param {"read"|"draw"|"review"} props.mode 모드
 * @param {boolean} props.visible 필기 보이기
 * @param {boolean} props.showResolved 반영한 필기도 보이기
 * @param {{tool:string, color:string, width:number, allowTouch:boolean}} props.pen 쓰기 도구(draw 모드)
 * @param {string} props.contentKey 본문이 바뀌면 달라지는 값(위치 다시 계산)
 */
export default function NoteSurface({ notes, mode = "read", visible = true, showResolved = false, pen, contentKey, children }) {
  const surfaceRef = useRef(null);
  const captureRef = useRef(null);
  const liveRef = useRef(null);
  const activeRef = useRef(null); // { pointerId, points, eraser, erased }
  const lastGroupRef = useRef(null); // { key, blockIndex, tool, color, width, at }
  const [blocks, setBlocks] = useState([]);
  const [surfaceWidth, setSurfaceWidth] = useState(0);
  const [openMarker, setOpenMarker] = useState(null);

  const measure = useCallback(() => {
    const surface = surfaceRef.current;
    if (!surface) return;
    setBlocks(collectBlocks(surface));
    setSurfaceWidth(surface.clientWidth);
  }, []);

  // 본문을 그린 뒤, 그리고 상자 크기가 바뀔 때마다(회전·창 크기·글꼴 로딩) 블록 위치를 다시 잽니다.
  useLayoutEffect(() => { measure(); }, [measure, contentKey]);
  useEffect(() => {
    const el = surfaceRef.current;
    if (!el || typeof ResizeObserver !== "function") return undefined;
    const observer = new ResizeObserver(() => measure());
    observer.observe(el);
    return () => observer.disconnect();
  }, [measure]);

  const shown = useMemo(() => (visible
    ? notes.groups.filter((g) => showResolved || !g.resolved)
    : []), [notes.groups, visible, showResolved]);
  const placed = useMemo(() => {
    /* 제자리를 찾은 필기들의 순번 변화로, 글자가 바뀐 블록의 지금 순번을 가늠합니다 */
    const found = notes.groups
      .map((g) => ({ g, r: resolveBlock(g, blocks) }))
      .filter(({ r }) => r && !r.stale)
      .map(({ g, r }) => ({ from: g.blockIndex, to: r.block.index }));
    return shown
      .map((group) => ({ group, layout: layoutNote(group, blocks, estimateShift(group.blockIndex, found)) }))
      .filter((x) => x.layout);
  }, [notes.groups, shown, blocks]);

  const drawing = mode === "draw";
  const allowTouch = Boolean(pen?.allowTouch);

  // 펜으로 쓰는 동안에는 브라우저가 그 터치로 스크롤하지 않게 막습니다(pointerdown 이 touchstart 보다 먼저 옵니다).
  useEffect(() => {
    const el = captureRef.current;
    if (!el) return undefined;
    const block = (e) => { if (activeRef.current) e.preventDefault(); };
    el.addEventListener("touchstart", block, { passive: false });
    el.addEventListener("touchmove", block, { passive: false });
    return () => {
      el.removeEventListener("touchstart", block);
      el.removeEventListener("touchmove", block);
    };
  }, [drawing]);

  const pointOf = (e) => {
    const r = surfaceRef.current.getBoundingClientRect();
    return [e.clientX - r.left, e.clientY - r.top, normalizePressure(e.pointerType, e.pressure)];
  };

  const eraseAt = (x, y, merge) => {
    const hits = [];
    for (const { group, layout } of placed) {
      const reach = ERASER_RADIUS + (group.width * layout.scale) / 2;
      group.strokes.forEach((stroke) => {
        if (hitStroke(toScreen(layout, stroke), x, y, reach)) hits.push({ key: group.key, stroke });
      });
    }
    if (hits.length > 0) notes.erase(hits, merge);
    return hits.length > 0;
  };

  const drawLive = (points) => {
    if (!liveRef.current) return;
    const tool = pen.tool;
    liveRef.current.setAttribute("d", tool === "highlighter" ? centerlinePath(points) : outlinePath(points, pen.width));
  };

  const onPointerDown = (e) => {
    if (!drawing || activeRef.current || !shouldDraw(e.pointerType, allowTouch)) return;
    if (e.pointerType === "mouse" && e.button !== 0) return;
    e.preventDefault();
    try {
      captureRef.current?.setPointerCapture?.(e.pointerId); // 획이 상자 밖으로 나가도 끝까지 받습니다
    } catch { /* 이미 끝난 포인터면 잡지 않고 계속 씁니다 */ }
    const point = pointOf(e);
    if (pen.tool === "eraser") {
      const erased = eraseAt(point[0], point[1], false);
      activeRef.current = { pointerId: e.pointerId, eraser: true, erased };
      return;
    }
    activeRef.current = { pointerId: e.pointerId, points: [point] };
    drawLive(activeRef.current.points);
  };

  const onPointerMove = (e) => {
    const active = activeRef.current;
    if (!active || e.pointerId !== active.pointerId) return;
    e.preventDefault();
    const events = typeof e.nativeEvent?.getCoalescedEvents === "function" ? e.nativeEvent.getCoalescedEvents() : [];
    const list = events.length > 0 ? events : [e];
    if (active.eraser) {
      for (const ev of list) {
        const [x, y] = pointOf(ev);
        if (eraseAt(x, y, active.erased)) active.erased = true;
      }
      return;
    }
    let changed = false;
    for (const ev of list) changed = appendPoint(active.points, pointOf(ev)) || changed;
    if (changed) drawLive(active.points);
  };

  const finish = (e) => {
    const active = activeRef.current;
    if (!active || e.pointerId !== active.pointerId) return;
    activeRef.current = null;
    liveRef.current?.setAttribute("d", "");
    if (active.eraser) return;
    const [x0, y0] = active.points[0];
    const block = findBlockAt(blocks, x0, y0);
    if (!block) return;
    const last = lastGroupRef.current;
    const now = Date.now();
    const continuing = last && last.blockIndex === block.index && last.tool === pen.tool && last.color === pen.color
      && last.width === pen.width && now - last.at < GROUP_GAP_MS && notes.groups.find((g) => g.key === last.key);
    if (continuing) {
      const layout = layoutNote(continuing, blocks);
      const stroke = active.points.map(([x, y, p]) => [...toLocal(layout, x, y), p]);
      notes.addStroke({ groupKey: continuing.key, stroke });
      lastGroupRef.current = { ...last, at: now };
      return;
    }
    const key = notes.newKey();
    const stroke = active.points.map(([x, y, p]) => [x - x0, y - y0, p]);
    notes.addStroke({
      newGroup: { key, ...toAnchor(block, x0, y0), tool: pen.tool, color: pen.color, width: pen.width, resolved: false },
      stroke,
    });
    lastGroupRef.current = { key, blockIndex: block.index, tool: pen.tool, color: pen.color, width: pen.width, at: now };
  };

  const repin = (group, layout) => {
    notes.repin(group.key, { blockIndex: layout.block.index, blockHash: layout.block.hash });
    setOpenMarker(null);
  };

  const remove = (group) => {
    notes.removeGroup(group.key);
    setOpenMarker(null);
  };

  return (
    <div className={`note-surface${drawing ? " is-drawing" : ""}`} ref={surfaceRef}>
      {children}

      {/* 필기 그림층: 본문을 가리지 않고 누름도 통과시킵니다 */}
      <svg className="note-layer" aria-hidden="true">
        {placed.map(({ group, layout }) => <NoteGroup key={group.key} group={group} layout={layout} />)}
        {drawing && pen && (
          pen.tool === "highlighter"
            ? <path ref={liveRef} className="note-highlight" stroke={pen.color} strokeWidth={pen.width} d="" />
            : <path ref={liveRef} className="note-ink" fill={pen.tool === "eraser" ? "none" : pen.color} d="" />
        )}
      </svg>

      {/* 필기 모드에서만 입력을 받는 층. 손가락은 "손가락으로도 쓰기"를 켜야 씁니다 */}
      {drawing && (
        <div ref={captureRef} className={`note-capture${allowTouch ? " allow-touch" : ""}${pen?.tool === "eraser" ? " is-eraser" : ""}`}
          data-testid="note-capture"
          onPointerDown={onPointerDown} onPointerMove={onPointerMove} onPointerUp={finish} onPointerCancel={finish}
          onContextMenu={(e) => e.preventDefault()} />
      )}

      {/* 글이 바뀌어 위치를 확인해야 하는 필기 표시, 수정 화면의 반영함 단추 */}
      {placed.map(({ group, layout }) => {
        const box = boundsOf(group.strokes.flatMap((s) => toScreen(layout, s)));
        /* 여백에 쓴 필기의 표시가 상자 밖으로 잘리지 않게 안쪽으로 당깁니다 */
        const maxLeft = Math.max(0, surfaceWidth - 200);
        if (layout.stale) {
          return (
            <div key={`m-${group.key}`} className="note-marker" style={{ left: Math.max(0, Math.min(box.left, maxLeft)), top: Math.max(0, box.top - 30) }}>
              <button type="button" className="note-chip is-warn" aria-expanded={openMarker === group.key}
                onClick={() => setOpenMarker(openMarker === group.key ? null : group.key)}>
                글이 바뀌어 위치 확인 필요
              </button>
              {openMarker === group.key && (
                <span className="note-marker-menu">
                  <button type="button" className="note-chip" onClick={() => repin(group, layout)}>여기에 다시 고정</button>
                  <button type="button" className="note-chip is-danger" onClick={() => remove(group)}>필기 삭제</button>
                </span>
              )}
            </div>
          );
        }
        if (mode === "review") {
          return (
            <div key={`r-${group.key}`} className="note-marker" style={{ left: Math.max(0, Math.min(box.right - 64, maxLeft + 130)), top: Math.max(0, box.top - 30) }}>
              <button type="button" className={`note-chip${group.resolved ? " is-done" : ""}`} aria-pressed={group.resolved}
                onClick={() => notes.setResolved(group.key, !group.resolved)}>
                {group.resolved ? "반영함 ✓" : "반영함"}
              </button>
            </div>
          );
        }
        return null;
      })}
    </div>
  );
}
