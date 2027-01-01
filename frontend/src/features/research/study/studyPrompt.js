/**
 * 학습실 프롬프트를 만듭니다. 복사해서 ChatGPT·Claude 대화창에 붙여 넣는 용도이고 API 를 부르지 않습니다.
 * 본문은 markdown 원문 그대로 넣고, 원문 안의 ``` 와 섞이지 않도록 바깥 울타리를 ~~~~ 로 둡니다(AI 검토와 같은 방식).
 *
 * @author 길태형
 */
import { TYPE_LABEL } from "./labels";

/* 이미 저장된 문제를 프롬프트에 넣는 최대 개수 */
const MAX_EXISTING = 50;

const DIFFICULTY_GUIDE = {
  basic: "기초 — 핵심 개념과 용어를 정확히 아는지 확인하는 문제",
  interview: "면접 — 면접관이 실제로 묻는 수준. 외운 정의보다 \"왜\" 그런지, 언제 쓰는지를 묻는 문제",
  advanced: "심화 — 꼬리 질문, 트레이드오프, 실무 상황 판단. 글 바깥 지식도 일부 허용",
};

const EXAMPLES = {
  choice: `    { "type": "choice", "difficulty": "interview",
      "question": "…", "choices": ["…", "…", "…", "…"], "answer": 2,
      "choiceExplanations": ["…", "…", "…", "…"],
      "explanation": "…", "source": "글 속 문장 그대로" }`,
  short: `    { "type": "short", "difficulty": "basic",
      "question": "…", "answers": ["MVCC", "다중 버전 동시성 제어"],
      "explanation": "…", "source": "글 속 문장 그대로" }`,
  essay: `    { "type": "essay", "difficulty": "interview",
      "question": "…", "modelAnswer": "…", "rubric": ["꼭 들어가야 할 점", "…"],
      "explanation": "…", "source": "글 속 문장 그대로" }`,
};

/**
 * 글 내용으로 문제를 만들어 달라는 프롬프트를 만듭니다.
 *
 * @param {{post:{title:string,summary?:string,bodyMd:string}, count:number, types:string[], difficulty:string, existing?:string[]}} options 조건
 * @return {string} 프롬프트
 */
export function buildQuestionPrompt({ post, count, types, difficulty, existing = [] }) {
  const allowed = ["choice", "short", "essay"].filter((t) => types.includes(t));
  const prior = existing.slice(0, MAX_EXISTING);
  const priorSection = prior.length
    ? `\n## 이미 있는 문제 (이것과 겹치지 않게 내 주세요)\n${prior.map((q) => `- ${q}`).join("\n")}\n`
    : "";
  return `당신은 기술 면접 대비 문제를 내는 선생님입니다. 아래 글을 읽고 한국어로 문제를 만들어 주세요.

## 조건
- 문제 수: ${count}개
- 허용 유형: ${allowed.map((t) => TYPE_LABEL[t]).join(", ")} (type 값: ${allowed.join(", ")})
- 난이도: ${DIFFICULTY_GUIDE[difficulty]} (difficulty 값: ${difficulty})

## 규칙
- 기초·면접 문제는 글 내용만으로 답할 수 있어야 합니다.
- 모든 문제에 "source" 로 근거가 된 문장 하나를 글에서 그대로 복사해 넣어 주세요(고치거나 요약하지 말 것).
- 객관식 오답 보기는 그럴듯하게 만들고, 정답 위치가 한쪽에 몰리지 않게 고르게 섞어 주세요.
- 객관식 "answer" 는 1부터 센 정답 보기 번호입니다(첫 보기 = 1).
- 단답형 "answers" 에는 정답으로 인정할 표현을 모두 넣어 주세요.
- 서술형 "rubric" 에는 답에 꼭 들어가야 할 점을 나눠 적어 주세요.
${priorSection}
## 답변 형식
아래 모양의 \`\`\`json 코드 블록 하나로만 답해 주세요. 다른 설명은 붙이지 마세요.

\`\`\`json
{
  "questions": [
${allowed.map((t) => EXAMPLES[t]).join(",\n")}
  ]
}
\`\`\`

## 글 정보
제목: ${post.title ?? ""}${post.summary ? `\n요약: ${post.summary}` : ""}

## 본문 (markdown)
~~~~markdown
${post.bodyMd ?? ""}
~~~~
`;
}

/**
 * 서술형 답을 채점해 달라는 프롬프트를 만듭니다.
 *
 * @param {{question:string, rubric:string[], modelAnswer:string, answer:string}} options 문제와 내 답
 * @return {string} 프롬프트
 */
export function buildGradingPrompt({ question, rubric, modelAnswer, answer }) {
  return `당신은 기술 면접관입니다. 아래 서술형 문제에 대한 제 답을 채점해 주세요.

## 문제
${question}

## 채점 기준 (꼭 들어가야 할 점)
${(rubric ?? []).map((r) => `- ${r}`).join("\n")}

## 모범 답안
${modelAnswer ?? ""}

## 제 답
~~~~
${answer ?? ""}
~~~~

## 답변 형식
- 첫 줄에 ○(맞음), △(일부 맞음), ×(틀림) 중 하나만 적어 주세요.
- 채점 기준마다 들어갔는지 빠졌는지 알려 주세요.
- 틀린 설명이 있으면 무엇이 틀렸는지, 어떻게 고치면 되는지 알려 주세요.
`;
}
