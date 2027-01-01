import { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { postApi, questionApi, studyApi } from "../../api/client";
import usePageTitle from "../../components/usePageTitle";
import { formatAccuracy } from "../../study/studyFormat";
import "../../styles/study.css";

/* 풀이 주소. 카테고리를 고른 상태면 함께 넘깁니다 */
function solvePath(mode, category) {
  const params = new URLSearchParams({ mode });
  if (category) params.set("category", category);
  return `/research/library/study/solve?${params}`;
}

/* 풀 문제가 없으면 누를 수 없는 버튼, 있으면 풀이 링크. label 은 화면 읽기용 이름(보이는 글자가 짧을 때) */
function SolveButton({ to, enabled, solid, label, className = "", children }) {
  const classes = `btn btn-sm ${solid ? "btn-solid" : "btn-ghost"} ${className}`.trim();
  return enabled ? <Link className={classes} to={to} aria-label={label}>{children}</Link>
    : <button type="button" className={classes} disabled aria-label={label}>{children}</button>;
}

/* 오늘 할 것 한 줄: 숫자 · 이름 · 설명 + 오른쪽 풀기 버튼. 숫자가 있는 첫 줄(primary)은 강조합니다 */
function TodoRow({ label, hint, count, to, action, primary }) {
  return (
    <li role="group" aria-label={label} className={`study-todo${primary ? " is-primary" : ""}${count === 0 ? " is-empty" : ""}`}>
      <strong className="study-todo-num">{count}</strong>
      <span className="study-todo-text">
        <span className="study-todo-label">{label}</span>
        <span className="study-todo-hint">{hint}</span>
      </span>
      {action && (
        <SolveButton to={to} enabled={count > 0} solid={primary} label={action} className="study-todo-go">
          풀기
        </SolveButton>
      )}
    </li>
  );
}

/**
 * 학습실 홈입니다. 오늘 복습·오답 노트·새 문제·확인 필요를 숫자와 풀기 버튼이 함께 있는 줄로, 이번 주 기록, 글별 문제집을 보여 줍니다.
 * 카테고리(주소 ?category=)를 고르면 숫자·이번 주 기록·문제집이 그 카테고리로 좁혀집니다(연속일은 전체).
 *
 * @author 길태형
 */
export default function StudyHomePage() {
  usePageTitle("학습실");
  const [params, setParams] = useSearchParams();
  const category = params.get("category") ?? "";
  const [categories, setCategories] = useState([]);
  const [response, setResponse] = useState(null);
  const [reload, setReload] = useState(0);
  const requestKey = JSON.stringify([category, reload]);
  const summary = response?.key === requestKey ? response.data : null;
  const error = response?.key === requestKey ? response.error : null;
  // 문제집 선택 삭제: 선택 모드와 고른 글 주소들
  const [selecting, setSelecting] = useState(false);
  const [picked, setPicked] = useState(() => new Set());
  const [deleting, setDeleting] = useState(false);

  useEffect(() => {
    let alive = true;
    postApi.categories("all").then((c) => alive && setCategories(c?.items ?? [])).catch(() => {});
    return () => { alive = false; };
  }, []);

  useEffect(() => {
    let alive = true;
    studyApi.summary(category || null)
      .then((data) => alive && setResponse({ key: requestKey, data }))
      .catch((e) => alive && setResponse({ key: requestKey, error: e.message }));
    return () => { alive = false; };
  }, [category, reload, requestKey]);

  const toggleSelecting = () => { setSelecting(!selecting); setPicked(new Set()); };
  const togglePick = (slug) => setPicked((prev) => {
    const next = new Set(prev);
    if (next.has(slug)) next.delete(slug); else next.add(slug);
    return next;
  });

  /* 고른 문제집을 확인받고 하나씩 지운 뒤 숫자와 목록을 다시 불러옵니다. 실패하면 알리고 남은 것은 그대로 둡니다 */
  const removePicked = async () => {
    const chosen = summary.sets.filter((s) => picked.has(s.slug));
    const questionCount = chosen.reduce((n, s) => n + s.count, 0);
    if (!window.confirm(`문제집 ${chosen.length}개(문제 ${questionCount}개)를 지웁니다. 풀이 기록도 함께 사라지고 되돌릴 수 없습니다.`)) return;
    setDeleting(true);
    try {
      for (const s of chosen) await questionApi.removeAllForPost(s.slug);
    } catch (e) {
      window.alert(`일부 문제집을 지우지 못했습니다: ${e.message}`);
    } finally {
      setDeleting(false);
      setSelecting(false);
      setPicked(new Set());
      setReload((r) => r + 1);
    }
  };

  const choose = (value) => setParams(value ? { category: value } : {}, { replace: true });

  return (
    <section className="study-page">
      <h1 className="study-title">학습실</h1>
      {error && <p className="state-box" role="alert">{error}</p>}
      {!summary && !error && <p className="state-box" role="status">불러오는 중…</p>}
      {summary && (
        <>
          {/* 오늘 할 것: 숫자와 풀기 버튼을 한 줄에. 풀 문제가 있는 첫 줄을 강조합니다 */}
          <ul className="study-todos">
            {(() => {
              const rows = [
                { label: "오늘 복습", hint: "복습 날짜가 된 문제", count: summary.due, mode: "due", action: "오늘 복습 풀기" },
                { label: "오답 노트", hint: "틀렸거나 일부 맞은 문제", count: summary.wrong, mode: "wrong", action: "오답 다시 풀기" },
                { label: "새 문제", hint: "아직 한 번도 안 푼 문제", count: summary.fresh, mode: "new", action: "새 문제 풀기" },
              ];
              const primary = rows.find((r) => r.count > 0)?.mode;
              return rows.map((r) => (
                <TodoRow key={r.mode} label={r.label} hint={r.hint} count={r.count} to={solvePath(r.mode, category)}
                  action={r.action} primary={r.mode === primary} />
              ));
            })()}
            <TodoRow label="확인 필요" hint="글이 바뀌어 다시 볼 문제(문제집에서 확인)" count={summary.stale} />
          </ul>
          <p className="study-week">
            이번 주 {summary.weekCount}문제 · 정답률 {formatAccuracy(summary.weekAccuracy)} · 연속 {summary.streakDays}일
          </p>

          {/* 글별 문제집 */}
          <div className="study-sets-head">
            <h2>문제집</h2>
            {summary.sets.length > 0 && (
              <button type="button" className="text-btn study-select-toggle" onClick={toggleSelecting} disabled={deleting}>
                {selecting ? "선택 취소" : "선택"}
              </button>
            )}
            <label className="study-category"><span>카테고리</span>
              <select aria-label="카테고리" value={category} onChange={(e) => choose(e.target.value)}>
                <option value="">전체</option>
                {categories.map((c) => <option key={c.id} value={c.id}>{c.label}</option>)}
              </select>
            </label>
          </div>
          {summary.sets.length === 0 ? (
            <p className="study-empty">글 상세의 '문제 만들기'로 첫 문제를 만들어 보세요</p>
          ) : (
            <ul className="study-sets" aria-label="문제집 목록">
              {summary.sets.map((s) => (
                <li key={s.slug} className={`study-set${selecting ? " is-selecting" : ""}${picked.has(s.slug) ? " is-picked" : ""}`}
                  onClick={selecting ? (e) => { if (e.target.type !== "checkbox") togglePick(s.slug); } : undefined}>
                  {selecting && (
                    <input type="checkbox" className="study-set-check" checked={picked.has(s.slug)} onChange={() => togglePick(s.slug)}
                      aria-label={`${s.title} 선택`} />
                  )}
                  <div className="study-set-main">
                    {/* 선택 중에는 제목을 눌러도 이동하지 않고 고르기만 합니다 */}
                    {selecting ? <span className="study-set-name">{s.title}</span>
                      : <Link to={`/research/library/study/posts/${encodeURIComponent(s.slug)}`}>{s.title}</Link>}
                    {s.status === "draft" && <span className="status-badge">정리 중</span>}
                    <span className="study-set-meta">
                      {s.count}문제 · {s.accuracy == null ? "아직 안 풂" : `정답률 ${formatAccuracy(s.accuracy)}`}
                      {s.due > 0 ? ` · 복습 ${s.due}` : ""}
                    </span>
                  </div>
                  {!selecting && (
                    <Link className="btn btn-ghost btn-sm" aria-label={`${s.title} 풀기`}
                      to={`/research/library/study/solve?${new URLSearchParams({ mode: "post", post: s.slug })}`}>풀기</Link>
                  )}
                </li>
              ))}
            </ul>
          )}
          {/* 선택 모드에서는 섞어 풀기 대신 전체 선택·삭제 줄 */}
          {selecting ? (
            <div className="study-select-bar">
              <button type="button" className="btn btn-ghost btn-sm" disabled={deleting}
                onClick={() => setPicked(new Set(summary.sets.map((s) => s.slug)))}>전체 선택</button>
              <button type="button" className="btn btn-sm btn-danger-solid" disabled={picked.size === 0 || deleting} onClick={removePicked}>
                {deleting ? "지우는 중…" : `선택한 ${picked.size}개 삭제`}
              </button>
            </div>
          ) : (
          <SolveButton to={solvePath("mix", category)} enabled={summary.sets.length > 0} className="study-mix">전체에서 섞어 풀기 20문제</SolveButton>
          )}
        </>
      )}
    </section>
  );
}
