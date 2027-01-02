import { useCallback, useEffect, useRef, useState } from "react";
import { noteApi } from "../api/client";
import { localResearchActive } from "../../../offline/storage.js";
import * as S from "./noteState";

/** 마지막 변경 뒤 서버에 저장하기까지 기다리는 시간(ms). */
export const NOTE_SAVE_DELAY_MS = 700;

/* 서버로 보낼 본문 */
function anchorOf(g) {
  return { blockIndex: g.blockIndex, blockHash: g.blockHash, anchorX: g.anchorX, anchorY: g.anchorY, refWidth: g.refWidth };
}

/**
 * 글 하나의 필기를 불러오고, 바뀐 묶음만 잠시 뒤 자동으로 저장합니다(만들기·획 바꾸기·지우기).
 * 저장은 한 번에 하나씩 차례로 보내 순서가 꼬이지 않게 합니다.
 *
 * @author 길태형
 * @version 1.0, 손글씨 필기 추가
 * @param {string} slug 글 주소
 * @param {boolean} enabled false 면 불러오지 않습니다
 * @returns {object} 묶음 목록, 바꾸는 함수들, 저장 상태
 */
export default function useNotes(slug, enabled = true) {
  const [state, setState] = useState(() => S.initialState());
  const [status, setStatus] = useState("idle"); // idle | loading | saving | saved | error
  const [loadedSlug, setLoadedSlug] = useState(null);
  const [failedRequest, setFailedRequest] = useState(null);
  const [loadAttempt, setLoadAttempt] = useState(0);
  const ready = enabled && loadedSlug === slug;
  const stateRef = useRef(state);
  const savedRef = useRef(new Map());
  const runningRef = useRef(null);
  const againRef = useRef(false);
  const timerRef = useRef(null);
  const nextKey = useRef(0);

  const update = useCallback((fn) => {
    const next = fn(stateRef.current);
    stateRef.current = next;
    setState(next);
  }, []);

  useEffect(() => {
    if (!enabled || !slug) return undefined;
    let alive = true;
    noteApi.list(slug)
      .then((notes) => {
        if (!alive) return;
        const groups = (notes ?? []).map(S.fromServer);
        savedRef.current = new Map(groups.map((g) => [g.key, { id: g.id, shape: S.savedShape(g) }]));
        const initial = S.initialState(groups);
        stateRef.current = initial;
        setState(initial);
        setLoadedSlug(slug);
        setStatus("idle");
      })
      .catch(() => alive && setFailedRequest({ slug, loadAttempt }));
    return () => { alive = false; };
  }, [slug, enabled, loadAttempt]);

  /* 저장 상태와 비교해 바뀐 것만 보냅니다. 도는 중에 또 바뀌면 끝난 뒤 한 번 더 돕니다. */
  const flush = useCallback(async () => {
    if (runningRef.current) { againRef.current = true; return runningRef.current; }
    const run = Promise.resolve().then(async () => {
      setStatus("saving");
      try {
        do {
          againRef.current = false;
          const { creates, updates, deletes } = S.diffForSave(stateRef.current.groups, savedRef.current);
          for (const g of creates) {
            const body = { anchor: anchorOf(g), tool: g.tool, color: g.color, width: g.width, strokes: g.strokes };
            const created = await noteApi.create(slug, body);
            savedRef.current.set(g.key, { id: created.id, shape: S.savedShape({ ...g, resolved: false }) });
            if (g.resolved) againRef.current = true;
            update((s) => S.assignId(s, g.key, created.id));
          }
          for (const g of updates) {
            const { id } = savedRef.current.get(g.key);
            await noteApi.update(slug, id, { strokes: g.strokes, resolved: g.resolved, anchor: anchorOf(g) });
            savedRef.current.set(g.key, { id, shape: S.savedShape(g) });
          }
          for (const d of deletes) {
            await noteApi.remove(slug, d.id).catch((e) => { if (e.status !== 404) throw e; });
            savedRef.current.delete(d.key);
          }
        } while (againRef.current);
        setStatus("saved");
        return true;
      } catch {
        setStatus("error");
        return false;
      } finally {
        runningRef.current = null;
      }
    });
    runningRef.current = run;
    return run;
  }, [slug, update]);

  const schedule = useCallback(() => {
    clearTimeout(timerRef.current);
    if (localResearchActive()) {
      timerRef.current = null;
      flush();
      return;
    }
    timerRef.current = setTimeout(() => {
      timerRef.current = null;
      flush();
    }, NOTE_SAVE_DELAY_MS);
  }, [flush]);

  // 브라우저 탭을 닫거나 앱에서 다른 화면으로 이동할 때 대기 중인 획을 전송한다.
  useEffect(() => {
    const flushPending = () => {
      if (!timerRef.current) return runningRef.current;
      clearTimeout(timerRef.current);
      timerRef.current = null;
      return flush();
    };
    const onSync = (event) => {
      const save = flushPending();
      event.detail?.waitUntil?.(save);
    };
    window.addEventListener("pagehide", flushPending);
    window.addEventListener("odyssey:flush-research", onSync);
    return () => {
      window.removeEventListener("pagehide", flushPending);
      window.removeEventListener("odyssey:flush-research", onSync);
      flushPending();
    };
  }, [flush]);

  const change = useCallback((fn) => {
    if (!ready) return;
    update(fn);
    schedule();
  }, [ready, update, schedule]);

  return {
    groups: state.groups,
    ready,
    status: ready ? status : failedRequest?.slug === slug && failedRequest?.loadAttempt === loadAttempt ? "load-error" : "loading",
    reload: () => setLoadAttempt((attempt) => attempt + 1),
    canUndo: state.past.length > 0,
    canRedo: state.future.length > 0,
    newKey: () => { nextKey.current += 1; return `l${nextKey.current}`; },
    addStroke: (action) => change((s) => S.addStroke(s, action)),
    erase: (hits, merge) => change((s) => S.eraseStrokes(s, hits, merge)),
    removeGroup: (key) => change((s) => S.removeGroup(s, key)),
    setResolved: (key, resolved) => change((s) => S.patchGroup(s, key, { resolved })),
    repin: (key, anchor) => change((s) => S.patchGroup(s, key, anchor)),
    undo: () => change(S.undo),
    redo: () => change(S.redo),
    flush,
  };
}
