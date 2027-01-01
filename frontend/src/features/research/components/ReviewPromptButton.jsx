import { useEffect, useState } from "react";
import { createPortal } from "react-dom";
import { buildReviewPrompt, copyText } from "./reviewPrompt";

/**
 * "AI 검토" 버튼: 글로 검토 프롬프트를 만들어 클립보드에 복사합니다.
 * 복사가 막힌 환경이면 프롬프트를 상자에 보여 주어 직접 복사할 수 있게 합니다.
 */
export default function ReviewPromptButton({ post }) {
  const [state, setState] = useState("idle"); // idle | copied | manual
  const [prompt, setPrompt] = useState("");

  useEffect(() => {
    if (state !== "copied") return undefined;
    const timer = setTimeout(() => setState("idle"), 2500);
    return () => clearTimeout(timer);
  }, [state]);

  const copy = async () => {
    const text = buildReviewPrompt(post);
    setPrompt(text);
    setState((await copyText(text)) ? "copied" : "manual");
  };

  return (
    <>
      <button type="button" className="btn btn-ghost btn-sm" onClick={copy}
        title="오탈자·잘못된 내용 검토 프롬프트를 복사합니다. AI 대화창에 붙여 넣으세요.">
        {state === "copied" ? "복사됨 ✓" : "AI 검토"}
      </button>
      <span className="sr-only" role="status">{state === "copied" ? "검토 프롬프트를 복사했습니다. AI 대화창에 붙여 넣으세요." : ""}</span>
      {/* 더보기 메뉴가 접혀도 복사 상자를 표시한다. */}
      {state === "manual" && createPortal(
        <div className="review-manual" role="dialog" aria-label="AI 검토 프롬프트">
          <p>자동 복사가 막혀 있습니다. 아래 내용을 전체 선택해 복사한 뒤 AI 대화창에 붙여 넣으세요.</p>
          <textarea readOnly value={prompt} onFocus={(e) => e.target.select()} aria-label="검토 프롬프트" />
          <button type="button" className="btn btn-sm" onClick={() => setState("idle")}>닫기</button>
        </div>,
        document.getElementById("research-library"),
      )}
    </>
  );
}
