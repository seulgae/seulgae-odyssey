import { useCallback, useEffect, useRef, useState } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import { questionApi, studyApi } from "../../api/client";
import usePageTitle from "../../components/usePageTitle";
import { copyText } from "../../components/reviewPrompt";
import SolveCard from "../../study/SolveCard";
import { isShortCorrect } from "../../study/gradeShort";
import { buildGradingPrompt } from "../../study/studyPrompt";
import "../../styles/study.css";

const MODE_LABEL = { due: "오늘 복습", wrong: "오답 다시", new: "새 문제", mix: "섞어 풀기", post: "글 문제집" };
/* 서버가 한 번에 주는 최대 개수. 이만큼 받았으면 더 남았을 수 있습니다 */
const LIMIT = 20;
/* 다시 받으면 남은 문제가 나오는 모드(푼 문제는 복습일이 밀려 빠짐) */
const MORE_MODES = ["due", "wrong", "new"];

/* 서버 순서와 상관없이 섞습니다 */
function shuffle(list) {
  return list.map((q) => [Math.random(), q]).sort((a, b) => a[0] - b[0]).map(([, q]) => q);
}

/**
 * 문제 풀이 화면입니다(/study/solve?mode=…). 객관식·단답형은 바로 채점하고, 서술형은 채점 프롬프트를 복사한 뒤
 * 직접 ○△× 를 고릅니다. 기록은 결과 화면을 떠날 때(다음·그만 풀기·결과 보기) 한 문제씩 보냅니다.
 *
 * @author 길태형
 */
export default function SolvePage() {
  usePageTitle("문제 풀기");
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const mode = params.get("mode") ?? "mix";
  const post = params.get("post");
  const category = params.get("category");

  const [phase, setPhase] = useState("loading");
  const [loadError, setLoadError] = useState(null);
  const [questions, setQuestions] = useState([]);
  const [received, setReceived] = useState(0);
  const [index, setIndex] = useState(0);
  const [draft, setDraft] = useState(null);
  // 키보드로 보기를 고르자마자 Enter 가 와도(다시 그리기 전) 고른 값으로 채점하도록 최신 답을 따로 붙잡아 둡니다.
  const draftRef = useRef(null);
  const chooseDraft = useCallback((value) => { draftRef.current = value; setDraft(value); }, []);
  const [outcome, setOutcome] = useState(null);
  const [copied, setCopied] = useState(null);
  const [recording, setRecording] = useState(false);
  const [recordFailed, setRecordFailed] = useState(false);
  const [results, setResults] = useState([]);
  const [round, setRound] = useState(0);
  const sending = useRef(false);

  const start = useCallback((list) => {
    setQuestions(shuffle(list));
    setIndex(0);
    chooseDraft(null);
    setOutcome(null);
    setResults([]);
    setRecordFailed(false);
    setPhase(list.length ? "solving" : "empty");
  }, [chooseDraft]);

  useEffect(() => {
    let alive = true;
    studyApi.questions({ mode, post, category })
      .then((list) => {
        if (!alive) return;
        setReceived(list?.length ?? 0);
        start(list ?? []);
      })
      .catch((e) => { if (alive) { setLoadError(e.message); setPhase("error"); } });
    return () => { alive = false; };
  }, [mode, post, category, round, start]);

  const current = questions[index];

  const submit = useCallback(() => {
    if (!current || outcome) return;
    const picked = draftRef.current;
    if (current.type === "choice") {
      if (picked == null) return;
      setOutcome({ result: picked === current.answerIndex ? "correct" : "wrong", answer: String(picked) });
    } else {
      const answer = String(picked ?? "").trim();
      if (!answer) return;
      if (current.type === "short") setOutcome({ result: isShortCorrect(answer, current.acceptedAnswers) ? "correct" : "wrong", answer });
      else setOutcome({ result: null, answer });
    }
  }, [current, outcome]);

  /* 결과 화면을 떠나며 기록을 보냅니다. 성공하면 true */
  const record = async () => {
    if (sending.current) return false;
    sending.current = true;
    setRecording(true);
    setRecordFailed(false);
    try {
      await questionApi.attempt(current.id, { result: outcome.result, answer: outcome.answer });
      return true;
    } catch {
      setRecordFailed(true);
      return false;
    } finally {
      sending.current = false;
      setRecording(false);
    }
  };

  const next = async () => {
    if (!(await record())) return;
    const done = [...results, { question: current, result: outcome.result }];
    setResults(done);
    chooseDraft(null);
    setOutcome(null);
    setCopied(null);
    if (index + 1 < questions.length) setIndex(index + 1);
    else setPhase("done");
  };

  const stop = async () => {
    if (outcome?.result && !(await record())) return;
    navigate("/research/library/study");
  };

  /* 키보드: 1~6 보기 고르기, Enter 제출(입력 칸 안에서는 쓰지 않음) */
  useEffect(() => {
    if (phase !== "solving" || !current) return undefined;
    const onKey = (e) => {
      const tag = e.target?.tagName;
      if ((tag === "TEXTAREA" || tag === "SELECT" || (tag === "INPUT" && e.target.type !== "radio")) || outcome) return;
      if (current.type === "choice" && /^[1-6]$/.test(e.key) && Number(e.key) <= current.choices.length) {
        chooseDraft(Number(e.key) - 1);
      } else if (e.key === "Enter") {
        submit();
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [phase, current, outcome, submit, chooseDraft]);

  const copyGrading = async () => {
    const prompt = buildGradingPrompt({ question: current.question, rubric: current.rubric, modelAnswer: current.modelAnswer, answer: outcome.answer });
    setCopied((await copyText(prompt)) ? "복사했습니다" : "복사하지 못했습니다");
  };

  if (phase === "loading") return <section className="study-page"><p className="state-box" role="status">문제를 불러오는 중…</p></section>;
  if (phase === "error") return <section className="study-page"><p className="state-box" role="alert">{loadError}</p></section>;
  if (phase === "empty") {
    return (
      <section className="study-page">
        <p className="state-box">풀 문제가 없습니다</p>
        <Link className="btn btn-ghost btn-sm" to="/research/library/study">학습실로</Link>
      </section>
    );
  }

  if (phase === "done") {
    const count = (r) => results.filter((x) => x.result === r).length;
    const missed = results.filter((x) => x.result !== "correct");
    return (
      <section className="study-page">
        <h1 className="study-title">다 풀었습니다</h1>
        <p className="solve-summary">맞음 {count("correct")} · 일부 {count("partial")} · 틀림 {count("wrong")}</p>
        {missed.length > 0 && (
          <ul className="solve-missed">
            {missed.map((x) => <li key={x.question.id}>{x.result === "partial" ? "△" : "×"} {x.question.question}</li>)}
          </ul>
        )}
        <div className="solve-actions">
          {missed.length > 0 && (
            <button type="button" className="btn btn-solid btn-sm" onClick={() => start(missed.map((x) => x.question))}>틀린 것만 다시</button>
          )}
          {received >= LIMIT && MORE_MODES.includes(mode) && (
            <button type="button" className="btn btn-ghost btn-sm" onClick={() => { setPhase("loading"); setRound((r) => r + 1); }}>더 풀기</button>
          )}
          <Link className="btn btn-ghost btn-sm" to="/research/library/study">학습실로</Link>
        </div>
      </section>
    );
  }

  const last = index + 1 === questions.length;
  return (
    <section className="study-page">
      <div className="solve-top">
        <p className="solve-progress">{MODE_LABEL[mode] ?? mode} · {index + 1} / {questions.length}</p>
        <button type="button" className="text-btn" onClick={stop} disabled={recording}>그만 풀기</button>
      </div>
      <SolveCard key={`${current.id}-${index}`} question={current} draft={draft} onDraft={chooseDraft} outcome={outcome}
        onSubmit={submit} onGrade={(result) => setOutcome((o) => ({ ...o, result }))}
        onOverride={() => setOutcome((o) => ({ ...o, result: "correct", overridden: true }))}
        onCopyPrompt={copyGrading} copied={copied} />
      {outcome?.result && (
        <div className="solve-actions">
          {recordFailed ? (
            <button type="button" className="btn btn-solid btn-sm" onClick={next} disabled={recording}>
              기록을 저장하지 못했습니다. 다시 시도
            </button>
          ) : (
            <button type="button" className="btn btn-solid btn-sm" onClick={next} disabled={recording}>{last ? "결과 보기" : "다음"}</button>
          )}
        </div>
      )}
    </section>
  );
}
