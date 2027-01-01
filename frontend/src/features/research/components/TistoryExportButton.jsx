import { useState } from "react";
import { createPortal } from "react-dom";
import { postApi } from "../api/client";
import { copyText } from "./reviewPrompt";
import { internalSlugs, toTistoryMarkdown } from "./tistoryMarkdown";
import { formatDotDate } from "./format";

/** 링크된 다른 글들의 제목을 가져옵니다. 못 가져온 글은 링크 글자만 남깁니다. */
async function fetchTitles(slugs) {
  const entries = await Promise.all(slugs.map((s) => postApi.get(s).then((p) => [s, p.title]).catch(() => null)));
  return Object.fromEntries(entries.filter(Boolean));
}

/**
 * "티스토리" 버튼: 본문을 티스토리 마크다운 모드용으로 바꿔 복사하고,
 * 제목·카테고리·태그·요약은 따로 복사할 수 있게 작은 창으로 보여 줍니다.
 */
export default function TistoryExportButton({ post, categoryLabel }) {
  const [open, setOpen] = useState(false);
  const [body, setBody] = useState("");
  const [busy, setBusy] = useState(false);
  const [copied, setCopied] = useState(null);

  const copy = async (key, text) => {
    const ok = await copyText(text);
    setCopied(ok ? key : `${key}-fail`);
  };

  const start = async () => {
    if (post.status === "draft" && !window.confirm("아직 정리 중인 글입니다. 그래도 복사할까요?")) return;
    setBusy(true);
    try {
      const titles = await fetchTitles(internalSlugs(post.bodyMd ?? ""));
      const converted = toTistoryMarkdown(post.bodyMd ?? "", titles);
      setBody(converted);
      setOpen(true);
      await copy("body", converted);
    } finally {
      setBusy(false);
    }
  };

  const fields = [
    ["title", "제목", post.title],
    ["category", "카테고리", categoryLabel ?? post.categoryId],
    ["tags", "태그", (post.tags ?? []).join(", ")],
    ["summary", "요약", post.summary ?? ""],
    ["date", "작성일", formatDotDate(post.createdAt)],
  ].filter(([, , v]) => v);

  return (
    <>
      <button type="button" className="btn btn-ghost btn-sm" onClick={start} disabled={busy}
        title="티스토리 마크다운 모드에 붙여 넣을 본문을 복사합니다">
        {busy ? "변환 중…" : "티스토리"}
      </button>
      {/* 더보기 메뉴가 접혀도 복사 창을 표시한다. */}
      {open && createPortal(
        <div className="export-panel" role="dialog" aria-label="티스토리로 옮기기">
          <div className="export-head">
            <strong>티스토리로 옮기기</strong>
            <button type="button" className="text-btn" onClick={() => { setOpen(false); setCopied(null); }}>닫기</button>
          </div>
          <p className="export-guide">
            {copied === "body" ? "본문을 복사했습니다. " : copied === "body-fail" ? "자동 복사가 막혔습니다. 아래 본문을 직접 복사하세요. " : ""}
            티스토리 글쓰기에서 <b>기본모드 → 마크다운</b> 으로 바꾼 뒤 붙여 넣으세요.
          </p>
          <dl className="export-fields">
            {fields.map(([key, label, value]) => (
              <div key={key}>
                <dt>{label}</dt>
                <dd>{value}</dd>
                <button type="button" className="text-btn" onClick={() => copy(key, value)} aria-label={`${label} 복사`}>
                  {copied === key ? "복사됨" : "복사"}
                </button>
              </div>
            ))}
          </dl>
          <textarea readOnly value={body} aria-label="티스토리 본문" onFocus={(e) => e.target.select()} />
          <button type="button" className="btn btn-solid btn-sm" onClick={() => copy("body", body)}>
            {copied === "body" ? "본문 복사됨 ✓" : "본문 복사"}
          </button>
        </div>,
        document.getElementById("research-library"),
      )}
    </>
  );
}
