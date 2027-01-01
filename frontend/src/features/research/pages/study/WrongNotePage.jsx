import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { questionApi, studyApi } from "../../api/client";
import usePageTitle from "../../components/usePageTitle";
import { QuestionHead } from "../../study/QuestionCard";
import { answerText, myAnswerText } from "../../study/studyFormat";
import "../../styles/study.css";

/**
 * 오답 노트(/study/wrong)입니다. 오답 노트에 든 문제를 글별로 묶어 내 답·정답·틀린 횟수를 보여 주고, 직접 뺄 수 있습니다.
 *
 * @author 길태형
 */
export default function WrongNotePage() {
  usePageTitle("오답 노트");
  const [items, setItems] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    let alive = true;
    studyApi.wrong().then((list) => alive && setItems(list ?? [])).catch((e) => alive && setError(e.message));
    return () => { alive = false; };
  }, []);

  const removeFromNote = async (id) => {
    try {
      await questionApi.patch(id, { inWrongNote: false });
      setItems((list) => list.filter((it) => it.question.id !== id));
    } catch (e) {
      window.alert(e.message);
    }
  };

  /* 글별로 묶습니다(처음 나온 순서 유지) */
  const groups = [];
  for (const it of items ?? []) {
    let g = groups.find((x) => x.slug === it.question.postSlug);
    if (!g) groups.push((g = { slug: it.question.postSlug, title: it.question.postTitle, items: [] }));
    g.items.push(it);
  }

  return (
    <section className="study-page">
      <h1 className="study-title">오답 노트</h1>
      {error && <p className="state-box" role="alert">{error}</p>}
      {!items && !error && <p className="state-box" role="status">불러오는 중…</p>}
      {items && items.length === 0 && <p className="state-box">오답 노트가 비어 있습니다</p>}
      {items && items.length > 0 && (
        <>
          <div className="study-actions"><Link className="btn btn-solid btn-sm" to="/research/library/study/solve?mode=wrong">오답 다시 풀기</Link></div>
          {groups.map((g) => (
            <section key={g.slug} className="wrong-group">
              <h2><Link to={`/research/library/study/posts/${encodeURIComponent(g.slug)}`}>{g.title}</Link></h2>
              {g.items.map(({ question: q, lastAnswer, wrongCount }) => (
                <article key={q.id} className="qc-card">
                  <QuestionHead question={q} />
                  <p className="wrong-mine">내 답: {myAnswerText(q, lastAnswer)}</p>
                  {q.type === "essay" ? (
                    <details><summary>모범 답안</summary><p>{answerText(q)}</p></details>
                  ) : (
                    <p className="wrong-answer">정답: {answerText(q)}</p>
                  )}
                  <p className="qc-review">틀린 횟수 {wrongCount}</p>
                  <button type="button" className="text-btn" onClick={() => removeFromNote(q.id)}>오답 노트에서 빼기</button>
                </article>
              ))}
            </section>
          ))}
        </>
      )}
    </section>
  );
}
