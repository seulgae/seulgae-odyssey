import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { postApi, questionApi, studyApi } from "../../api/client";
import usePageTitle from "../../components/usePageTitle";
import QuestionForm from "../../study/QuestionForm";
import { QuestionHead, ReviewLine } from "../../study/QuestionCard";
import { tidyQuestion, toQuestionRequest, validateQuestion } from "../../study/parseQuestions";
import { formatAccuracy } from "../../study/studyFormat";
import "../../styles/study.css";

/* 한 문제 카드: 확인·숨기기·고치기·지우기 */
function SetCard({ question: q, onChanged, onRemoved }) {
  const [editing, setEditing] = useState(null);
  const [errors, setErrors] = useState([]);
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(null);

  const run = async (action) => {
    setBusy(true);
    setFailed(null);
    try {
      await action();
    } catch (e) {
      setFailed(e.message);
    } finally {
      setBusy(false);
    }
  };

  const save = () => {
    const body = tidyQuestion(editing);
    const problems = validateQuestion(body);
    setErrors(problems);
    if (problems.length) return;
    run(async () => { onChanged(await questionApi.update(q.id, body)); setEditing(null); });
  };

  const remove = () => {
    if (!window.confirm("이 문제를 지울까요? 풀이 기록도 함께 지워집니다.")) return;
    run(async () => { await questionApi.remove(q.id); onRemoved(q.id); });
  };

  return (
    <li className={`qc-card${q.stale ? " is-stale" : ""}${q.hidden ? " is-hidden" : ""}`}>
      {q.stale && (
        <p className="solve-stale">
          확인 필요 — 출처 글이 바뀌었습니다{" "}
          <button type="button" className="btn btn-ghost btn-sm" disabled={busy}
            onClick={() => run(async () => onChanged(await questionApi.patch(q.id, { checked: true })))}>지금 글과 맞음</button>
        </p>
      )}
      <QuestionHead question={q} />
      <ReviewLine question={q} />
      {q.hidden && <p className="qc-hidden">숨김</p>}
      <div className="qc-actions">
        <button type="button" className="text-btn" onClick={() => { setEditing(editing ? null : toQuestionRequest(q)); setErrors([]); }}>
          {editing ? "고치기 닫기" : "고치기"}
        </button>
        <button type="button" className="text-btn" disabled={busy}
          onClick={() => run(async () => onChanged(await questionApi.patch(q.id, { hidden: !q.hidden })))}>
          {q.hidden ? "보이기" : "숨기기"}
        </button>
        <button type="button" className="text-btn danger" disabled={busy} onClick={remove}>지우기</button>
      </div>
      {editing && (
        <div className="qc-edit">
          <QuestionForm value={editing} onChange={setEditing} />
          {errors.map((e) => <p key={e} className="qg-error">⚠ {e}</p>)}
          <button type="button" className="btn btn-solid btn-sm" onClick={save} disabled={busy}>저장</button>
        </div>
      )}
      {failed && <p className="qg-error" role="alert">{failed}</p>}
    </li>
  );
}

/**
 * 글별 문제집(/study/posts/:slug)입니다. 그 글의 문제를 모두 보여 주고 고치기·숨기기·지우기·확인을 합니다.
 * 글이 바뀌어 확인이 필요한 문제는 맨 위로 모읍니다.
 *
 * @author 길태형
 */
export default function StudySetPage() {
  const { slug } = useParams();
  const [post, setPost] = useState(null);
  const [questions, setQuestions] = useState(null);
  const [accuracy, setAccuracy] = useState(null);
  const [error, setError] = useState(null);
  usePageTitle(post ? `${post.title} 문제집` : "글별 문제집");

  useEffect(() => {
    let alive = true;
    Promise.all([postApi.get(slug), questionApi.listForPost(slug)])
      .then(([p, list]) => { if (alive) { setPost(p); setQuestions(list ?? []); } })
      .catch((e) => alive && setError(e.message));
    studyApi.summary(null)
      .then((s) => alive && setAccuracy(s?.sets?.find((x) => x.slug === slug)?.accuracy ?? null))
      .catch(() => {});
    return () => { alive = false; };
  }, [slug]);

  if (error) return <section className="study-page"><p className="state-box" role="alert">{error}</p></section>;
  if (!post || !questions) return <section className="study-page"><p className="state-box" role="status">불러오는 중…</p></section>;

  const ordered = [...questions].sort((a, b) => Number(b.stale) - Number(a.stale));
  const replace = (next) => setQuestions((list) => list.map((x) => (x.id === next.id ? next : x)));
  const removeOne = (id) => setQuestions((list) => list.filter((x) => x.id !== id));

  return (
    <section className="study-page">
      <h1 className="study-title"><Link to={`/research/${encodeURIComponent(slug)}`}>{post.title}</Link></h1>
      <p className="study-week">문제 {questions.length}개 · 정답률 {formatAccuracy(accuracy)}</p>
      <div className="study-actions">
        <Link className="btn btn-solid btn-sm" to={`/research/library/study/solve?${new URLSearchParams({ mode: "post", post: slug })}`}>이 글 풀기</Link>
        <Link className="btn btn-ghost btn-sm" to={`/research/${encodeURIComponent(slug)}?quiz=1`}>문제 더 만들기</Link>
      </div>
      {ordered.length === 0 ? (
        <p className="state-box">아직 문제가 없습니다</p>
      ) : (
        <ul className="qc-list">
          {ordered.map((q) => <SetCard key={q.id} question={q} onChanged={replace} onRemoved={removeOne} />)}
        </ul>
      )}
    </section>
  );
}
