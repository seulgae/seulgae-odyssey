import MarkdownView from "../components/MarkdownView";
import { DIFFICULTY_LABEL, RESULT_LABEL, TYPE_LABEL } from "./labels";

const CIRCLED = ["①", "②", "③", "④", "⑤", "⑥"];
const VERDICT = { correct: "맞았습니다", partial: "일부 맞았습니다", wrong: "틀렸습니다" };

/**
 * 풀이 화면의 문제 한 장입니다. 제출 전에는 답 입력, 제출 뒤에는 채점 결과·해설·근거를 보여 줍니다.
 * 상태(입력한 답, 결과)는 부모가 들고 있고 이 컴포넌트는 그리기만 합니다.
 *
 * @author 길태형
 * @param {object} props question, draft, onDraft, outcome({result, answer, overridden}|null), onSubmit, onGrade, onOverride, onCopyPrompt, copied
 */
export default function SolveCard({ question: q, draft, onDraft, outcome, onSubmit, onGrade, onOverride, onCopyPrompt, copied }) {
  const submitted = outcome != null;
  const canSubmit = q.type === "choice" ? draft != null : String(draft ?? "").trim() !== "";

  return (
    <article className="solve-card">
      {q.stale && (
        <p className="solve-stale" role="note">출처 글이 바뀌었습니다 — 문제가 지금 글과 맞는지 확인하세요</p>
      )}
      <p className="solve-meta">
        <span className="qg-tag">[{TYPE_LABEL[q.type]} · {DIFFICULTY_LABEL[q.difficulty]}]</span> {q.postTitle}
      </p>
      <div className="solve-question"><MarkdownView source={q.question ?? ""} /></div>

      {/* 답 입력 */}
      {q.type === "choice" ? (
        <div className="solve-choices" role="radiogroup" aria-label="보기">
          {q.choices.map((c, i) => {
            const mark = submitted ? (i === q.answerIndex ? " is-answer" : i === draft ? " is-picked" : "") : "";
            return (
              <label key={i} className={`solve-choice${mark}`}>
                <input type="radio" name={`solve-${q.id}`} checked={draft === i} disabled={submitted}
                  onChange={() => onDraft(i)} aria-label={`${CIRCLED[i]} ${c}`} />
                <span>{CIRCLED[i]} {c}</span>
              </label>
            );
          })}
        </div>
      ) : (
        <textarea className="solve-input" aria-label="내 답" rows={q.type === "essay" ? 6 : 1} value={draft ?? ""}
          readOnly={submitted} onChange={(e) => onDraft(e.target.value)} />
      )}

      {!submitted && (
        <div className="solve-actions">
          <button type="button" className="btn btn-solid btn-sm" onClick={onSubmit} disabled={!canSubmit}>제출</button>
        </div>
      )}

      {/* 서술형: 채점 프롬프트, 모범 답안, ○△× 고르기 */}
      {submitted && q.type === "essay" && (
        <section className="solve-essay">
          <button type="button" className="btn btn-ghost btn-sm" onClick={onCopyPrompt}>채점 프롬프트 복사</button>
          {copied && <span className="qg-note" role="status">{copied}</span>}
          <h3>모범 답안</h3>
          <div><MarkdownView source={q.modelAnswer ?? ""} /></div>
          <h3>채점 기준</h3>
          <ul>{(q.rubric ?? []).map((r) => <li key={r}>{r}</li>)}</ul>
          <div className="solve-grade" role="group" aria-label="채점">
            {["correct", "partial", "wrong"].map((r) => (
              <button key={r} type="button" className={`btn btn-sm ${outcome.result === r ? "btn-solid" : "btn-ghost"}`}
                aria-pressed={outcome.result === r} onClick={() => onGrade(r)}>{RESULT_LABEL[r]}</button>
            ))}
          </div>
        </section>
      )}

      {/* 결과와 해설 */}
      {submitted && outcome.result && (
        <section className={`solve-result is-${outcome.result}`}>
          <p className="solve-verdict">
            <strong>{VERDICT[outcome.result]}</strong>
            {q.type === "choice" && outcome.result !== "correct" && <span> 정답 {CIRCLED[q.answerIndex]}</span>}
          </p>
          {q.type === "short" && <p className="solve-accepted">인정 답: {q.acceptedAnswers.join(", ")}</p>}
          {q.type === "short" && (outcome.overridden
            ? <p className="qg-note">맞음으로 처리함</p>
            : outcome.result === "wrong" && (
              <button type="button" className="btn btn-ghost btn-sm" onClick={onOverride}>내 답도 맞음으로 처리</button>
            ))}
          <div className="solve-explanation"><MarkdownView source={q.explanation ?? ""} /></div>
          {q.type === "choice" && q.choiceExplanations && (
            <details className="solve-choice-notes" open>
              <summary>보기별 해설</summary>
              <ol>{q.choiceExplanations.map((e, i) => <li key={i}><span className="solve-mark">{CIRCLED[i]}</span> <span>{e}</span></li>)}</ol>
            </details>
          )}
          {q.sourceQuote && (
            <p className="solve-source">
              <span>근거: “{q.sourceQuote}”</span>{" "}
              {q.sourceBlockIndex != null && (
                <a href={`/research/${encodeURIComponent(q.postSlug)}#block-${q.sourceBlockIndex}`} target="_blank" rel="noopener noreferrer">
                  글에서 보기
                </a>
              )}
            </p>
          )}
        </section>
      )}
    </article>
  );
}
