import { useId } from "react";
import { DIFFICULTY_LABEL, TYPE_LABEL } from "./labels";

/* 유형을 바꿀 때 그 유형에 필요한 칸을 빈 값으로 채웁니다 */
function withType(value, type) {
  return {
    ...value,
    type,
    choices: type === "choice" ? (value.choices?.length >= 2 ? value.choices : ["", ""]) : null,
    answerIndex: type === "choice" ? (value.answerIndex ?? 0) : null,
    choiceExplanations: type === "choice" ? value.choiceExplanations ?? null : null,
    acceptedAnswers: type === "short" ? (value.acceptedAnswers?.length ? value.acceptedAnswers : [""]) : null,
    modelAnswer: type === "essay" ? value.modelAnswer ?? "" : null,
    rubric: type === "essay" ? (value.rubric?.length ? value.rubric : [""]) : null,
  };
}

/* 글자 목록 칸(인정 답, 채점 기준): 줄마다 입력과 삭제, 끝에 추가 */
function TextList({ label, values, onChange, min = 1 }) {
  return (
    <fieldset className="qf-list">
      <legend>{label}</legend>
      {values.map((v, i) => (
        <div className="qf-row" key={i}>
          <input aria-label={`${label} ${i + 1}`} value={v}
            onChange={(e) => onChange(values.map((x, j) => (j === i ? e.target.value : x)))} />
          {values.length > min && (
            <button type="button" className="text-btn" aria-label={`${label} ${i + 1} 삭제`}
              onClick={() => onChange(values.filter((_, j) => j !== i))}>삭제</button>
          )}
        </div>
      ))}
      <button type="button" className="text-btn" onClick={() => onChange([...values, ""])}>{label} 추가</button>
    </fieldset>
  );
}

/**
 * 문제 하나를 고치는 입력 양식입니다. 유형에 따라 보기·정답 / 인정 답 / 모범 답안·채점 기준 칸이 바뀝니다.
 * 값은 서버 저장 요청(QuestionRequestDTO)과 같은 모양이고, 바뀔 때마다 onChange 로 새 값을 넘깁니다.
 *
 * @author 길태형
 * @param {{value: object, onChange: (next: object) => void}} props 값과 변경 함수
 */
export default function QuestionForm({ value, onChange }) {
  const id = useId();
  const set = (patch) => onChange({ ...value, ...patch });
  const choices = value.choices ?? [];
  const explanations = value.choiceExplanations ?? choices.map(() => "");

  /* 보기를 늘리거나 줄일 때 보기별 해설과 정답 번호를 함께 맞춥니다 */
  const setChoices = (nextChoices, nextExplanations, nextAnswer = value.answerIndex) => {
    const filled = nextExplanations.some((e) => e.trim() !== "");
    set({ choices: nextChoices, choiceExplanations: filled ? nextExplanations : null, answerIndex: nextAnswer });
  };

  return (
    <div className="question-form">
      <div className="qf-line">
        <label>유형
          <select value={value.type} onChange={(e) => onChange(withType(value, e.target.value))}>
            {Object.entries(TYPE_LABEL).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
          </select>
        </label>
        <label>난이도
          <select value={value.difficulty} onChange={(e) => set({ difficulty: e.target.value })}>
            {Object.entries(DIFFICULTY_LABEL).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
          </select>
        </label>
      </div>
      <label>문제
        <textarea rows={3} value={value.question ?? ""} onChange={(e) => set({ question: e.target.value })} />
      </label>

      {/* 객관식: 보기, 정답, 보기별 해설 */}
      {value.type === "choice" && (
        <fieldset className="qf-list">
          <legend>보기</legend>
          {choices.map((c, i) => (
            <div className="qf-choice" key={i}>
              <label className="qf-answer">
                <input type="radio" name={`${id}-answer`} aria-label={`정답 ${i + 1}`} checked={value.answerIndex === i}
                  onChange={() => set({ answerIndex: i })} />
              </label>
              <input aria-label={`보기 ${i + 1}`} value={c}
                onChange={(e) => setChoices(choices.map((x, j) => (j === i ? e.target.value : x)), explanations)} />
              <input aria-label={`보기 ${i + 1} 해설`} placeholder="보기 해설(선택)" value={explanations[i] ?? ""}
                onChange={(e) => setChoices(choices, explanations.map((x, j) => (j === i ? e.target.value : x)))} />
              {choices.length > 2 && (
                <button type="button" className="text-btn" aria-label={`보기 ${i + 1} 삭제`}
                  onClick={() => {
                    const answer = value.answerIndex === i ? 0 : value.answerIndex > i ? value.answerIndex - 1 : value.answerIndex;
                    setChoices(choices.filter((_, j) => j !== i), explanations.filter((_, j) => j !== i), answer);
                  }}>삭제</button>
              )}
            </div>
          ))}
          {choices.length < 6 && (
            <button type="button" className="text-btn" onClick={() => setChoices([...choices, ""], [...explanations, ""])}>
              보기 추가
            </button>
          )}
        </fieldset>
      )}

      {/* 단답형: 인정 답 */}
      {value.type === "short" && (
        <TextList label="인정 답" values={value.acceptedAnswers ?? [""]} onChange={(v) => set({ acceptedAnswers: v })} />
      )}

      {/* 서술형: 모범 답안, 채점 기준 */}
      {value.type === "essay" && (
        <>
          <label>모범 답안
            <textarea rows={4} value={value.modelAnswer ?? ""} onChange={(e) => set({ modelAnswer: e.target.value })} />
          </label>
          <TextList label="채점 기준" values={value.rubric ?? [""]} onChange={(v) => set({ rubric: v })} />
        </>
      )}

      <label>해설
        <textarea rows={3} value={value.explanation ?? ""} onChange={(e) => set({ explanation: e.target.value })} />
      </label>
      <label>근거 문장
        <textarea rows={2} value={value.sourceQuote ?? ""} onChange={(e) => set({ sourceQuote: e.target.value || null })} />
      </label>
    </div>
  );
}
