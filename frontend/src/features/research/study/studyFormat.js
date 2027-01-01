/**
 * 학습실 숫자 표기입니다.
 *
 * @author 길태형
 */

/** 0~1 정답률을 "76%" 로, 없으면 "—" 로 씁니다. */
export function formatAccuracy(ratio) {
  return ratio == null ? "—" : `${Math.round(ratio * 100)}%`;
}

/**
 * 문제의 정답을 한 줄 글로 씁니다: 객관식은 정답 보기 글, 단답은 첫 인정 답, 서술은 모범 답안.
 *
 * @author 길태형
 * @param {object} q 문제 응답
 * @return {string} 정답 글
 */
export function answerText(q) {
  if (q.type === "choice") return q.choices?.[q.answerIndex] ?? "";
  if (q.type === "short") return q.acceptedAnswers?.[0] ?? "";
  return q.modelAnswer ?? "";
}

/**
 * 낸 답 기록을 읽을 수 있는 글로 바꿉니다(객관식은 보기 번호 → 보기 글).
 *
 * @param {object} q 문제 응답
 * @param {string|null} answer 기록된 답
 * @return {string} 내 답 글
 */
export function myAnswerText(q, answer) {
  if (answer == null) return "—";
  if (q.type === "choice" && /^\d+$/.test(answer)) return q.choices?.[Number(answer)] ?? answer;
  return answer;
}
