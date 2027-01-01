import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { questionApi } from "../api/client";
import { copyText } from "../components/reviewPrompt";
import { DIFFICULTY_LABEL, TYPE_LABEL } from "./labels";
import { buildQuestionPrompt } from "./studyPrompt";
import { parseQuestions, tidyQuestion as tidy, validateQuestion } from "./parseQuestions";
import { collectBlocks, findSourceBlock } from "./sourceBlock";
import QuestionForm from "./QuestionForm";
import "../styles/study.css";

const COUNTS = [3, 5, 10, 15];

/**
 * 글 상세의 "문제 만들기" 대화 상자입니다. ① 조건을 골라 프롬프트를 복사하고, ② AI 답변을 붙여 넣어 읽고,
 * ③ 미리보기에서 고르거나 고친 뒤 한 번에 저장합니다. AI 를 직접 부르지 않습니다.
 *
 * @author 길태형
 * @param {{post: object, bodyRoot: () => Element|null, onClose: () => void}} props 글, 본문 요소, 닫기
 */
export default function QuestionGenerator({ post, bodyRoot, onClose }) {
  const [count, setCount] = useState(5);
  const [types, setTypes] = useState(["choice", "short", "essay"]);
  const [difficulty, setDifficulty] = useState("interview");
  const [existing, setExisting] = useState([]);
  const [copied, setCopied] = useState(null);
  const [answerText, setAnswerText] = useState("");
  const [parseError, setParseError] = useState(null);
  const [items, setItems] = useState([]);
  const [saving, setSaving] = useState(false);
  const [saveError, setSaveError] = useState(null);
  const [savedCount, setSavedCount] = useState(null);
  const dialogRef = useRef(null);

  useEffect(() => {
    dialogRef.current?.focus();
    let alive = true;
    questionApi.listForPost(post.slug)
      .then((list) => alive && setExisting((list ?? []).map((q) => q.question).reverse()))
      .catch(() => {});
    return () => { alive = false; };
  }, [post.slug]);

  /* 붙여 넣은 답변이나 미리보기가 남아 있으면 닫기 전에 묻습니다 */
  const requestClose = () => {
    if ((answerText.trim() || items.length > 0) && !window.confirm("붙여 넣은 답변과 미리보기가 사라집니다. 닫을까요?")) return;
    onClose();
  };

  const toggleType = (t) => setTypes((ts) => (ts.includes(t) ? ts.filter((x) => x !== t) : [...ts, t]));

  const copyPrompt = async () => {
    const prompt = buildQuestionPrompt({ post, count, types, difficulty, existing });
    setCopied((await copyText(prompt)) ? "복사했습니다. ChatGPT·Claude 에 붙여 넣으세요." : "복사하지 못했습니다.");
  };

  /* 근거 블록 번호와 오류를 다시 계산합니다 */
  const evaluate = (value, blocks) => {
    const next = { ...value, sourceBlockIndex: findSourceBlock(value.sourceQuote, blocks) };
    return { value: next, errors: validateQuestion(tidy(next)) };
  };

  const read = () => {
    setSavedCount(null);
    setSaveError(null);
    const result = parseQuestions(answerText);
    setParseError(result.error);
    const blocks = collectBlocks(bodyRoot?.() ?? null);
    setItems(result.items.map((item) => {
      if (!item.value) return { ...item, selected: false, editing: false };
      const { value, errors } = evaluate(item.value, blocks);
      return { no: item.no, value, errors, selected: errors.length === 0, editing: false };
    }));
  };

  const updateItem = (index, patch) => setItems((list) => list.map((it, i) => (i === index ? { ...it, ...patch } : it)));

  const editItem = (index, value) => {
    const { value: next, errors } = evaluate(value, collectBlocks(bodyRoot?.() ?? null));
    updateItem(index, { value: next, errors, ...(errors.length ? { selected: false } : {}) });
  };

  const chosen = items.filter((it) => it.selected && it.value && it.errors.length === 0);
  const okCount = items.filter((it) => it.value && it.errors.length === 0).length;

  const save = async () => {
    setSaving(true);
    setSaveError(null);
    try {
      await questionApi.createAll(post.slug, chosen.map((it) => tidy(it.value)));
      setSavedCount(chosen.length);
      setItems([]);
      setAnswerText("");
    } catch (e) {
      setSaveError(e.message);
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="qg-backdrop" onMouseDown={(e) => { if (e.target === e.currentTarget) requestClose(); }}>
      <div className="qg-dialog" role="dialog" aria-modal="true" aria-label="문제 만들기" tabIndex={-1} ref={dialogRef}
        onKeyDown={(e) => { if (e.key === "Escape") requestClose(); }}>
        <div className="qg-head">
          <h2>문제 만들기 · {post.title}</h2>
          <button type="button" className="text-btn" onClick={requestClose}>닫기</button>
        </div>

        {/* ① 조건과 프롬프트 복사 */}
        <section className="qg-step">
          <h3>① 조건</h3>
          <div className="qg-conditions">
            <label>문제 수
              <select value={count} onChange={(e) => setCount(Number(e.target.value))}>
                {COUNTS.map((n) => <option key={n} value={n}>{n}</option>)}
              </select>
            </label>
            <fieldset>
              <legend>유형</legend>
              {Object.entries(TYPE_LABEL).map(([k, v]) => (
                <label key={k} className="qg-option">
                  <input type="checkbox" checked={types.includes(k)} onChange={() => toggleType(k)} />{v}
                </label>
              ))}
            </fieldset>
            <fieldset>
              <legend>난이도</legend>
              {Object.entries(DIFFICULTY_LABEL).map(([k, v]) => (
                <label key={k} className="qg-option">
                  <input type="radio" name="qg-difficulty" checked={difficulty === k} onChange={() => setDifficulty(k)} />{v}
                </label>
              ))}
            </fieldset>
          </div>
          <button type="button" className="btn btn-solid btn-sm" onClick={copyPrompt} disabled={types.length === 0}>
            프롬프트 복사
          </button>
          {copied && <p className="qg-note" role="status">{copied}</p>}
        </section>

        {/* ② AI 답변 붙여 넣기 */}
        <section className="qg-step">
          <h3>② AI 답변 붙여 넣기</h3>
          <textarea aria-label="AI 답변" rows={6} value={answerText} onChange={(e) => setAnswerText(e.target.value)}
            placeholder="AI 가 준 답변을 그대로 붙여 넣으세요" />
          <button type="button" className="btn btn-ghost btn-sm" onClick={read} disabled={!answerText.trim()}>문제 읽기</button>
          {parseError && <p className="qg-error" role="alert">{parseError}</p>}
        </section>

        {/* ③ 미리보기와 저장 */}
        {items.length > 0 && (
          <section className="qg-step">
            <h3>③ 미리보기 ({items.length}개 중 {okCount}개 정상{items.length > okCount ? `, ${items.length - okCount}개 오류` : ""})</h3>
            <ul className="qg-cards">
              {items.map((it, i) => (
                <li key={it.no} className={`qg-card${it.errors.length ? " has-error" : ""}`}>
                  <div className="qg-card-head">
                    <input type="checkbox" aria-label={`${it.no}번 문제 선택`} checked={it.selected}
                      disabled={it.errors.length > 0} onChange={(e) => updateItem(i, { selected: e.target.checked })} />
                    {it.value && (
                      <span className="qg-tag">[{TYPE_LABEL[it.value.type] ?? it.value.type}·{DIFFICULTY_LABEL[it.value.difficulty] ?? it.value.difficulty}]</span>
                    )}
                    <span className="qg-question">{it.value?.question || "(문제 없음)"}</span>
                    {it.value && (
                      <span className={`qg-source${it.value.sourceBlockIndex == null ? " is-missing" : ""}`}>
                        {it.value.sourceBlockIndex == null ? "근거 못 찾음" : "근거 찾음"}
                      </span>
                    )}
                    {it.value && (
                      <button type="button" className="text-btn" onClick={() => updateItem(i, { editing: !it.editing })}>
                        {it.editing ? "접기" : "고치기"}
                      </button>
                    )}
                  </div>
                  {it.errors.map((e) => <p key={e} className="qg-error">⚠ {e}</p>)}
                  {it.editing && <QuestionForm value={it.value} onChange={(v) => editItem(i, v)} />}
                </li>
              ))}
            </ul>
            <button type="button" className="btn btn-solid btn-sm" onClick={save} disabled={saving || chosen.length === 0}>
              선택한 {chosen.length}개 저장
            </button>
          </section>
        )}
        {saveError && <p className="qg-error" role="alert">{saveError}</p>}
        {savedCount != null && (
          <p className="qg-done" role="status">
            <span>{savedCount}문제를 저장했습니다</span>{" "}
            <Link to={`/research/library/study/posts/${encodeURIComponent(post.slug)}`}>학습실 문제집에서 보기</Link>
          </p>
        )}
      </div>
    </div>
  );
}
