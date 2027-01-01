/**
 * AI 가 돌려준 문제 JSON 을 읽어 저장 요청 모양으로 바꿉니다. 문제마다 따로 검사해서
 * 한 문제가 틀려도 나머지는 저장할 수 있게 합니다. 검사 문구·조건은 서버(QuestionValidator)와 같습니다.
 *
 * @author 길태형
 */

export const PARSE_ERROR = "JSON 을 읽지 못했습니다. AI 답변의 JSON 부분을 그대로 붙여 넣어 주세요.";

const TYPES = ["choice", "short", "essay"];
const DIFFICULTIES = ["basic", "interview", "advanced"];

/*
 * 깨진 JSON 을 고쳐 봅니다(원문으로 읽지 못했을 때만). 굽은 따옴표는 구조 자리(괄호·쉼표·콜론 바로 뒤의 여는 따옴표,
 * 콜론·쉼표·닫는 괄호 바로 앞의 닫는 따옴표)에 있을 때만 곧은 따옴표로 바꿔 값 안의 강조 따옴표는 남기고,
 * 닫는 괄호 앞의 끝 쉼표를 지웁니다.
 */
function repair(text) {
  return text
    .replace(/([{[,:]\s*)[“”„‟]/g, "$1\"")
    .replace(/[“”„‟](\s*[:,}\]])/g, "\"$1")
    .replace(/,\s*([\]}])/g, "$1");
}

function tryParse(text) {
  try {
    return { ok: true, value: JSON.parse(text) };
  } catch {
    return { ok: false };
  }
}

/* open 위치의 괄호와 짝이 맞는 닫는 괄호까지 잘라 냅니다(문자열 안 괄호는 셈하지 않음) */
function balanced(text, open) {
  const pair = { "{": "}", "[": "]" };
  const stack = [];
  let inString = false;
  for (let i = open; i < text.length; i++) {
    const c = text[i];
    if (inString) {
      if (c === "\\") i++;
      else if (c === '"') inString = false;
    } else if (c === '"') inString = true;
    else if (c === "{" || c === "[") stack.push(pair[c]);
    else if (c === "}" || c === "]") {
      if (stack.pop() !== c) return null;
      if (stack.length === 0) return text.slice(open, i + 1);
    }
  }
  return null;
}

/* 한 후보 글에서 JSON 값을 꺼냅니다: 통째로 → 첫 [ 또는 { 부터 짝 괄호까지 → 첫 { 부터 짝 } 까지 */
function parseSource(source) {
  const whole = tryParse(source);
  if (whole.ok) return whole;
  const start = source.search(/[[{]/);
  if (start < 0) return { ok: false };
  const sliced = balanced(source, start);
  if (sliced) {
    const r = tryParse(sliced);
    if (r.ok) return r;
  }
  const brace = source.indexOf("{");
  if (brace >= 0 && brace !== start) {
    const objectOnly = balanced(source, brace);
    if (objectOnly) return tryParse(objectOnly);
  }
  return { ok: false };
}

/* 답변 글에서 JSON 값을 꺼냅니다(```json 블록이 있으면 그 안). 원문으로 먼저 읽고, 안 되면 고쳐서 다시 읽습니다 */
function extract(input) {
  const block = /```json\s*([\s\S]*?)```/i.exec(input);
  const raw = (block ? block[1] : input).trim();
  const first = parseSource(raw);
  return first.ok ? first : parseSource(repair(raw));
}

const text = (v) => (typeof v === "string" ? v.trim() : v == null ? "" : String(v).trim());
const list = (v, dropEmpty = true) => {
  if (!Array.isArray(v)) return null;
  const items = v.map(text);
  return dropEmpty ? items.filter((s) => s !== "") : items;
};

/*
 * 객관식 보기에서 빈 보기를 빼고, 정답 번호(AI 는 1부터)와 보기별 해설을 남은 보기에 맞춰 옮깁니다.
 * 정답이 빈 보기를 가리키거나 범위 밖이면 범위 밖 번호를 남겨 검사에서 오류가 나게 합니다.
 */
function choicePart(raw) {
  const all = Array.isArray(raw.choices) ? raw.choices.map(text) : null;
  let original = null;
  if (Number.isInteger(raw.answer)) original = raw.answer - 1;
  else if (Number.isInteger(raw.answerIndex)) original = raw.answerIndex;
  if (!all) return { choices: null, answerIndex: original, choiceExplanations: list(raw.choiceExplanations, false) };
  const kept = all.map((c, i) => (c !== "" ? i : -1)).filter((i) => i >= 0);
  let answerIndex = null;
  if (original != null) {
    answerIndex = original >= 0 && original < all.length && all[original] !== "" ? kept.indexOf(original) : -1;
  }
  const explanations = Array.isArray(raw.choiceExplanations) ? raw.choiceExplanations.map(text) : null;
  return {
    choices: kept.map((i) => all[i]),
    answerIndex,
    choiceExplanations: explanations && explanations.length === all.length ? kept.map((i) => explanations[i]) : explanations,
  };
}

/* AI 키 이름(answer 1부터, answers, source)을 저장 요청 키로 바꾸고 다른 유형의 칸은 버립니다 */
function toRequest(raw) {
  const type = text(raw.type);
  const isChoice = type === "choice";
  const choice = isChoice ? choicePart(raw) : { choices: null, answerIndex: null, choiceExplanations: null };
  const quote = text(raw.source ?? raw.sourceQuote);
  return {
    type,
    difficulty: text(raw.difficulty),
    question: text(raw.question),
    ...choice,
    acceptedAnswers: type === "short" ? list(raw.answers ?? raw.acceptedAnswers) : null,
    modelAnswer: type === "essay" ? text(raw.modelAnswer) : null,
    rubric: type === "essay" ? list(raw.rubric) : null,
    explanation: text(raw.explanation),
    sourceQuote: quote || null,
    sourceBlockIndex: null,
  };
}

/**
 * 저장 요청 하나를 검사합니다.
 *
 * @param {object} q 저장 요청
 * @return {string[]} 오류 문구(비었으면 정상)
 */
export function validateQuestion(q) {
  const errors = [];
  if (!TYPES.includes(q.type)) errors.push("유형은 choice, short, essay 중 하나여야 합니다.");
  if (!DIFFICULTIES.includes(q.difficulty)) errors.push("난이도는 basic, interview, advanced 중 하나여야 합니다.");
  if (!q.question) errors.push("문제가 비었습니다.");
  if (!q.explanation) errors.push("해설이 비었습니다.");
  if (q.type === "choice") {
    const n = q.choices?.length ?? 0;
    if (n < 2 || n > 6) {
      errors.push("보기는 2~6개여야 합니다.");
    } else {
      if (q.choices.some((c) => !c)) errors.push("빈 보기가 있습니다.");
      if (q.answerIndex == null || q.answerIndex < 0 || q.answerIndex >= n) errors.push("정답 번호가 보기 범위를 벗어났습니다.");
      if (q.choiceExplanations && q.choiceExplanations.length !== n) errors.push("보기별 해설 수가 보기 수와 다릅니다.");
    }
  } else if (q.type === "short") {
    if (!q.acceptedAnswers?.length) errors.push("인정 답이 1개 이상 있어야 합니다.");
  } else if (q.type === "essay") {
    if (!q.modelAnswer) errors.push("모범 답안이 비었습니다.");
    if (!q.rubric?.length) errors.push("채점 기준이 1개 이상 있어야 합니다.");
  }
  return errors;
}

/**
 * 붙여 넣은 AI 답변을 읽습니다. 예외를 던지지 않습니다.
 *
 * @param {string} input 붙여 넣은 글
 * @return {{error: string|null, items: Array<{no:number, value:object|null, errors:string[]}>}} 읽은 결과
 */
export function parseQuestions(input) {
  const parsed = extract(String(input ?? ""));
  if (!parsed.ok) return { error: PARSE_ERROR, items: [] };
  const root = parsed.value;
  const raws = Array.isArray(root) ? root : Array.isArray(root?.questions) ? root.questions : null;
  if (!raws) return { error: PARSE_ERROR, items: [] };
  const items = raws.map((raw, i) => {
    if (!raw || typeof raw !== "object" || Array.isArray(raw)) {
      return { no: i + 1, value: null, errors: ["문제 형식이 아닙니다."] };
    }
    const value = toRequest(raw);
    return { no: i + 1, value, errors: validateQuestion(value) };
  });
  return { error: null, items };
}

/**
 * 입력 양식 값을 저장 직전 모양으로 다듬습니다: 앞뒤 공백, 빈 목록 칸 제거, 다른 유형의 칸 비우기.
 *
 * @param {object} v 입력 양식 값
 * @return {object} 저장 요청
 */
export function tidyQuestion(v) {
  const list = (a) => (a == null ? null : a.map((s) => String(s ?? "").trim()).filter(Boolean));
  const explanations = v.choiceExplanations?.map((s) => String(s ?? "").trim());
  return {
    ...v,
    question: v.question?.trim() ?? "",
    choices: v.type === "choice" ? (v.choices ?? []).map((s) => String(s ?? "").trim()) : null,
    choiceExplanations: v.type === "choice" && explanations?.some(Boolean) ? explanations : null,
    acceptedAnswers: v.type === "short" ? list(v.acceptedAnswers) : null,
    modelAnswer: v.type === "essay" ? (v.modelAnswer ?? "").trim() : null,
    rubric: v.type === "essay" ? list(v.rubric) : null,
    explanation: v.explanation?.trim() ?? "",
    sourceQuote: v.sourceQuote?.trim() || null,
  };
}

/**
 * 서버의 문제 응답에서 저장 요청 칸만 골라냅니다(고치기 양식의 처음 값).
 *
 * @param {object} q 문제 응답
 * @return {object} 저장 요청 모양
 */
export function toQuestionRequest(q) {
  const keys = ["type", "difficulty", "question", "choices", "answerIndex", "choiceExplanations", "acceptedAnswers",
    "modelAnswer", "rubric", "explanation", "sourceQuote", "sourceBlockIndex"];
  return Object.fromEntries(keys.map((k) => [k, q[k] ?? null]));
}
