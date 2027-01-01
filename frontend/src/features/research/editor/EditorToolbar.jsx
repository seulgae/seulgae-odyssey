import { useState } from "react";
import { CODE_LANGS, SNIPPETS, codeSnippet } from "./snippets";

/** 본문 위 도구 막대. 누르면 onInsert(snippetText, { block }) 를 부릅니다. */
export default function EditorToolbar({ onInsert }) {
  const [lang, setLang] = useState("java");
  return (
    <div className="editor-toolbar" role="toolbar" aria-label="서식 삽입">
      {SNIPPETS.map((s) => (
        <span key={s.id} className="editor-toolbar-item">
          <button type="button" className="editor-tool" onClick={() => onInsert(s.id === "code" ? codeSnippet(lang) : s.text, { block: Boolean(s.block) })}>
            {s.label}
          </button>
          {s.id === "code" && (
            <select aria-label="코드 언어" value={lang} onChange={(e) => setLang(e.target.value)}>
              {CODE_LANGS.map((l) => <option key={l} value={l}>{l}</option>)}
            </select>
          )}
        </span>
      ))}
    </div>
  );
}
