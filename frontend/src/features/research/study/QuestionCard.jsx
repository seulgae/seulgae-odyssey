import { DIFFICULTY_LABEL, RESULT_LABEL, TYPE_LABEL } from "./labels";

/**
 * 문제 카드 머리: 유형·난이도 표시와 문제 글.
 *
 * @param {{question: object}} props 문제 응답
 */
export function QuestionHead({ question: q }) {
  return (
    <div className="qc-head">
      <span className="qg-tag">[{TYPE_LABEL[q.type]} · {DIFFICULTY_LABEL[q.difficulty]}]</span>
      <p className="qc-question">{q.question}</p>
    </div>
  );
}

/**
 * 마지막 결과와 다음 복습일 한 줄입니다.
 *
 * @param {{question: object}} props 문제 응답
 */
export function ReviewLine({ question: q }) {
  return (
    <p className="qc-review">
      {q.lastResult ? RESULT_LABEL[q.lastResult] : "아직 안 풂"}
      {q.nextReviewOn ? ` · 다음 복습 ${q.nextReviewOn}` : ""}
    </p>
  );
}
