/**
 * AI 검토 요청 프롬프트를 만듭니다. 복사해서 ChatGPT·Claude 같은 대화창에 붙여 넣으면
 * 오탈자·맞춤법, 사실·기술 오류, 어색한 문장을 표 형태로 돌려받을 수 있게 지시문과 글 원문을 함께 담습니다.
 * 본문은 markdown 원문 그대로 넣고, 원문 안의 ``` 와 섞이지 않도록 바깥 울타리를 ~~~~ 로 둡니다.
 */
export function buildReviewPrompt({ title, summary, tags, bodyMd }) {
  const meta = [
    `제목: ${title ?? ""}`,
    summary ? `요약: ${summary}` : null,
    tags?.length ? `태그: ${tags.join(", ")}` : null,
  ].filter(Boolean).join("\n");

  return `당신은 한국어 기술 블로그의 꼼꼼한 교정·검수 편집자입니다. 아래 글을 검토해 주세요.

## 검토 항목
1. 오탈자·맞춤법·띄어쓰기
2. 사실 또는 기술적으로 잘못된 내용 (명령어, 설정값, 개념 설명, 버전, 코드)
3. 앞뒤가 맞지 않거나 모호한 문장, 빠진 설명
4. 문장 다듬기 (뜻은 그대로, 더 읽기 쉽게)

## 답변 형식
- 항목별로 표로 정리: | 위치(문장 일부 인용) | 문제 | 고친 문장 | 이유 |
- 확실하지 않은 기술 지적은 "확인 필요"로 표시하고 근거를 적어 주세요.
- 문제가 없는 항목은 "없음"이라고 적어 주세요.
- 마지막에 전체 총평을 3줄 이내로 적어 주세요.
- 원문 전체를 다시 쓰지 말고 고칠 곳만 알려 주세요.

## 글 정보
${meta}

## 본문 (markdown)
~~~~markdown
${bodyMd ?? ""}
~~~~
`;
}

/** 클립보드에 복사합니다. 권한이 없거나 http 환경이면 숨긴 textarea 로 한 번 더 시도합니다. 성공하면 true. */
export async function copyText(text) {
  try {
    if (navigator.clipboard?.writeText) {
      await navigator.clipboard.writeText(text);
      return true;
    }
  } catch { /* 아래 방법으로 다시 시도 */ }
  try {
    const area = document.createElement("textarea");
    area.value = text;
    area.setAttribute("readonly", "");
    area.style.position = "fixed";
    area.style.opacity = "0";
    document.body.appendChild(area);
    area.select();
    const ok = document.execCommand?.("copy") ?? false;
    area.remove();
    return ok;
  } catch {
    return false;
  }
}
