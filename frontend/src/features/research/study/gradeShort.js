/**
 * 단답형 채점입니다. 대소문자, 공백, 문장부호·따옴표·괄호 차이는 같은 답으로 봅니다.
 *
 * @author 길태형
 */

/** 비교용으로 답을 정리합니다: 소문자, 공백과 .,!?'"“”‘’() 제거. */
export function normalizeAnswer(s) {
  return String(s ?? "").toLowerCase().replace(/[\s.,!?'"“”‘’()]/g, "");
}

/** 인정 답 중 하나와 정리한 글자가 같으면 true. */
export function isShortCorrect(answer, acceptedAnswers) {
  const mine = normalizeAnswer(answer);
  if (!mine || !Array.isArray(acceptedAnswers)) return false;
  return acceptedAnswers.some((a) => normalizeAnswer(a) === mine);
}
