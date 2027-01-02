import { useEffect, useLayoutEffect, useRef, useState } from "react";
import { useLocation, useNavigate, useParams } from "react-router-dom";
import { useAuth } from "../../../auth/authContext.js";
import { postApi } from "../api/client";
import EditorToolbar from "../editor/EditorToolbar";
import { DOCUMENT_TEMPLATES } from "../editor/documentTemplates";
import { insertSnippet } from "../editor/insert";
import MarkdownView from "../components/MarkdownView";
import "../styles/write.css";
import usePageTitle from "../components/usePageTitle";
import ReviewPromptButton from "../components/ReviewPromptButton";
import { clearDraft, draftKey, pickDraftToOffer, writeDraft } from "../editor/draft";
import { POST_STATUSES } from "../postStatus";
import useWritingViewport from "../editor/useWritingViewport";
import NotesSplit from "../notes/NotesSplit";

/** 입력을 멈춘 뒤 임시 저장까지 기다리는 시간(ms). */
export const AUTOSAVE_DELAY_MS = 800;

/** 저장하지 않은 채 다른 화면으로 갈 때 묻는 문구. */
export const LEAVE_MESSAGE = "저장하지 않은 내용이 있습니다. 이 화면을 떠날까요? (임시 저장본은 남겨 둡니다)";

const EMPTY_FIELDS = { slug: "", title: "", summary: "", category: "", tagsText: "", bodyMd: "", status: "draft" };

export const SLUG_PATTERN = /^[a-z0-9]+(?:-[a-z0-9]+)*$/;

/** 쉼표로 나눈 태그 입력을 정리합니다(공백 제거, 중복 제거). */
function parseTags(input) {
  return [...new Set(input.split(",").map((t) => t.trim()).filter(Boolean))];
}

/** 입력 오류 문구. 문제가 없으면 null. */
function validate({ slug, title, summary, categoryName, tags, bodyMd }) {
  if (!SLUG_PATTERN.test(slug)) return "주소(slug)는 영문 소문자·숫자와 하이픈(-)만 쓸 수 있습니다.";
  if (!title.trim()) return "제목을 입력해 주세요.";
  if (title.length > 200) return "제목은 200자 이하여야 합니다.";
  if (summary.length > 500) return "요약은 500자 이하여야 합니다.";
  if (categoryName.length > 80) return "카테고리 이름은 80자 이하여야 합니다.";
  if (tags.length > 20) return "태그는 20개까지 달 수 있습니다.";
  if (tags.some((t) => t.length > 40)) return "태그는 하나당 40자 이하여야 합니다.";
  if (!bodyMd.trim()) return "본문을 입력해 주세요.";
  return null;
}

/** 글쓰기(/write)와 수정(/write/:slug). 넓은 화면은 왼쪽 쓰기·오른쪽 미리보기, 1024px 아래는 탭 전환. 입력은 localStorage 에 임시 저장합니다. */
export default function WritePage() {
  const { slug: editSlug } = useParams();
  const { member } = useAuth();
  usePageTitle(editSlug ? "글 수정" : "새 글 쓰기");
  const editing = Boolean(editSlug);
  const navigate = useNavigate();
  const location = useLocation();
  const key = draftKey(member.memberId, editSlug);
  useWritingViewport();

  const [slug, setSlug] = useState(editSlug ?? "");
  const [title, setTitle] = useState("");
  const [summary, setSummary] = useState("");
  const [category, setCategory] = useState(""); // 카테고리 이름. 새 이름이면 저장할 때 만들어집니다.
  const [tagsText, setTagsText] = useState("");
  const [bodyMd, setBodyMd] = useState("");
  const [postStatus, setPostStatus] = useState("draft"); // 정리 상태. 새 글은 정리 중으로 시작합니다.
  const [categories, setCategories] = useState([]);
  const [tab, setTab] = useState("edit");
  // 필기 보며 수정. 글 상세의 "필기 보며 수정" 링크(?notes=1)로 오면 켠 채로 엽니다.
  const [withNotes, setWithNotes] = useState(() => new URLSearchParams(location.search).get("notes") === "1");
  const [loading, setLoading] = useState(editing);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState(null);
  const [loadFailed, setLoadFailed] = useState(false);
  const [saved, setSaved] = useState(null); // 마지막으로 불러오거나 저장한 내용(변경 여부 비교용)
  // 복원을 물어볼 임시 저장본. 답하기 전에는 자동 저장을 멈춰 저장본을 덮어쓰지 않습니다.
  const [offer, setOffer] = useState(() => (editing ? null : pickDraftToOffer(key, EMPTY_FIELDS)));
  const bodyRef = useRef(null);
  const flushDraft = useRef(() => {});
  const pendingCursor = useRef(null);

  useEffect(() => {
    let alive = true;
    postApi.categories("all")
      .then((c) => alive && setCategories(c?.items ?? []))
      .catch(() => alive && setError("카테고리를 불러오지 못했습니다."));
    return () => { alive = false; };
  }, []);

  useEffect(() => {
    if (!editing) return undefined;
    let alive = true;
    postApi.get(editSlug)
      .then((p) => {
        if (!alive) return;
        setSlug(p.slug);
        setTitle(p.title ?? "");
        setSummary(p.summary ?? "");
        setCategory(p.categoryLabel ?? "");
        setTagsText((p.tags ?? []).join(", "));
        setBodyMd(p.bodyMd ?? "");
        setPostStatus(p.status ?? "done");
        const loaded = { slug: p.slug, title: p.title ?? "", summary: p.summary ?? "", category: p.categoryLabel ?? "",
          tagsText: (p.tags ?? []).join(", "), bodyMd: p.bodyMd ?? "", status: p.status ?? "done" };
        setSaved(JSON.stringify([loaded.slug, loaded.title, loaded.summary, loaded.category, loaded.tagsText, loaded.bodyMd, loaded.status]));
        setOffer(pickDraftToOffer(key, loaded, p.updatedAt));
        setLoading(false);
      })
      .catch((e) => { if (alive) { setError(e.message); setLoadFailed(true); setLoading(false); } });
    return () => { alive = false; };
  }, [editing, editSlug, key]);

  const current = JSON.stringify([slug, title, summary, category, tagsText, bodyMd, postStatus]);
  const dirty = !loading && !loadFailed && current !== (saved ?? JSON.stringify(["", "", "", "", "", "", "draft"]));

  // 저장하지 않은 내용이 있으면 탭을 닫거나 새로고침할 때 한 번 물어봅니다.
  useEffect(() => {
    if (!dirty) return undefined;
    const warn = (e) => { e.preventDefault(); e.returnValue = ""; };
    window.addEventListener("beforeunload", warn);
    return () => window.removeEventListener("beforeunload", warn);
  }, [dirty]);

  /*
   * 임시 저장: 입력을 멈추고 AUTOSAVE_DELAY_MS 뒤에 저장합니다. 불러온(또는 저장한) 내용과 같아지면 저장본을 지웁니다.
   * 다른 앱으로 넘어가거나 탭이 숨겨질 때는 기다리지 않고 바로 저장합니다.
   */
  const autosaveOn = !loading && !loadFailed && !offer;
  useEffect(() => {
    const fields = { slug, title, summary, category, tagsText, bodyMd, status: postStatus };
    flushDraft.current = () => { if (autosaveOn && dirty) writeDraft(key, fields); };
    if (!autosaveOn) return undefined;
    const timer = setTimeout(() => (dirty ? writeDraft(key, fields) : clearDraft(key)), AUTOSAVE_DELAY_MS);
    return () => clearTimeout(timer);
  }, [autosaveOn, dirty, key, slug, title, summary, category, tagsText, bodyMd, postStatus]);

  useEffect(() => {
    const onHide = () => { if (document.visibilityState === "hidden") flushDraft.current(); };
    const onPageHide = () => flushDraft.current();
    document.addEventListener("visibilitychange", onHide);
    window.addEventListener("pagehide", onPageHide);
    return () => {
      document.removeEventListener("visibilitychange", onHide);
      window.removeEventListener("pagehide", onPageHide);
    };
  }, []);

  // 저장하지 않은 내용이 있으면 화면 안 링크(헤더 메뉴, 미리보기 속 링크)로 떠나기 전에 묻습니다.
  useEffect(() => {
    if (!dirty) return undefined;
    const guard = (e) => {
      const link = e.target.closest?.("a[href]");
      if (!link || e.defaultPrevented || e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;
      if (link.target === "_blank" || link.getAttribute("href").startsWith("#")) return;
      if (!window.confirm(LEAVE_MESSAGE)) { e.preventDefault(); e.stopPropagation(); }
    };
    document.addEventListener("click", guard, true);
    return () => document.removeEventListener("click", guard, true);
  }, [dirty]);

  const restoreDraft = () => {
    if (!editing) setSlug(offer.slug ?? "");
    setTitle(offer.title ?? "");
    setSummary(offer.summary ?? "");
    setCategory(offer.category ?? "");
    setTagsText(offer.tagsText ?? "");
    setBodyMd(offer.bodyMd ?? "");
    if (Object.hasOwn(POST_STATUSES, offer.status)) setPostStatus(offer.status);
    setOffer(null);
  };

  const discardDraft = () => {
    clearDraft(key);
    setOffer(null);
  };

  const cancel = () => {
    if (dirty && !window.confirm("저장하지 않은 내용이 사라집니다. 나갈까요?")) return;
    if (dirty) clearDraft(key);
    if (location.key !== "default") navigate(-1);
    else navigate(editing ? `/research/${encodeURIComponent(editSlug)}` : "/research");
  };

  // 조각을 넣은 뒤 커서를 맞춥니다.
  useLayoutEffect(() => {
    if (pendingCursor.current !== null && bodyRef.current) {
      const pos = pendingCursor.current;
      pendingCursor.current = null;
      bodyRef.current.focus();
      bodyRef.current.setSelectionRange(pos, pos);
    }
  }, [bodyMd]);

  const insert = (snippet, options) => {
    const el = bodyRef.current;
    const r = insertSnippet(bodyMd, el?.selectionStart ?? bodyMd.length, el?.selectionEnd ?? bodyMd.length, snippet, options);
    pendingCursor.current = r.cursor;
    setBodyMd(r.text);
  };

  const save = async (event) => {
    event.preventDefault();
    const payload = { slug, title: title.trim(), summary: summary.trim(), categoryName: category.trim(), tags: parseTags(tagsText), bodyMd, status: postStatus };
    const problem = validate(payload);
    if (problem) { setError(problem); return; }
    setSaving(true);
    setError(null);
    try {
      const result = editing ? await postApi.update(editSlug, payload) : await postApi.create(payload);
      setSaved(current); // 저장했으니 더 이상 변경 없음으로 봅니다.
      clearDraft(key);
      navigate(`/research/${encodeURIComponent(result?.slug ?? slug)}`);
    } catch (e) {
      setError(e.message);
      setSaving(false);
    }
  };

  if (loading) return <p className="state-box">글을 불러오는 중…</p>;
  if (loadFailed) return <p className="state-box" role="alert">{error}</p>;

  return (
    <form className="write" onSubmit={save} noValidate>
      <div className="write-header">
        <h1 className="write-heading">{editing ? "글 수정" : "글쓰기"}</h1>
        <div className="write-actions">
          <button type="submit" className="pill-button" disabled={saving}>{saving ? "저장 중…" : "저장"}</button>
          <button type="button" className="pill-button" onClick={cancel}>취소</button>
          <ReviewPromptButton post={{ title, summary, bodyMd, tags: parseTags(tagsText) }} />
        </div>
      </div>
      {error && <p className="write-error" role="alert">{error}</p>}

      {/* 임시 저장본 복원 묻기 */}
      {offer && (
        <div className="draft-offer" role="region" aria-label="임시 저장본">
          <p>
            {offer.savedAt ? <time dateTime={offer.savedAt}>{new Date(offer.savedAt).toLocaleString("ko-KR")}</time> : "이전"}에
            임시 저장한 내용이 있습니다.
          </p>
          <div className="draft-offer-actions">
            <button type="button" className="pill-button" onClick={restoreDraft}>임시 저장본 복원</button>
            <button type="button" className="pill-button" onClick={discardDraft}>버리기</button>
          </div>
        </div>
      )}

      <div className="write-meta">
        <label>주소(slug)
          <input value={slug} onChange={(e) => setSlug(e.target.value)} disabled={editing}
            placeholder="my-first-post" autoComplete="off" />
        </label>
        <label>제목
          <input value={title} onChange={(e) => setTitle(e.target.value)} maxLength={200} />
        </label>
        <label className="write-wide">요약
          <textarea value={summary} onChange={(e) => setSummary(e.target.value)} maxLength={500} rows={2} />
        </label>
        <label>카테고리
          <input value={category} onChange={(e) => setCategory(e.target.value)} list="category-options"
            maxLength={80} placeholder="비우면 없음, 새 이름은 저장할 때 생성" autoComplete="off" />
          <datalist id="category-options">
            {categories.map((c) => <option key={c.id} value={c.label} />)}
          </datalist>
        </label>
        <label>태그(쉼표로 구분)
          <input value={tagsText} onChange={(e) => setTagsText(e.target.value)} placeholder="Java, JPA" />
        </label>
        <div className="write-status" role="radiogroup" aria-label="상태">
          {Object.entries(POST_STATUSES).map(([value, { label }]) => (
            <label key={value} className="write-status-option">
              <input type="radio" name="post-status" value={value} checked={postStatus === value}
                onChange={() => setPostStatus(value)} />
              {label}
            </label>
          ))}
        </div>
      </div>

      {editing && (
        <button type="button" className="pill-button note-split-switch" aria-pressed={withNotes} onClick={() => setWithNotes(!withNotes)}>
          {withNotes ? "필기 닫기" : "필기 보며 수정"}
        </button>
      )}

      <NotesSplit enabled={editing && withNotes} slug={editSlug}>
      {/* 좁은 화면(1024px 아래)에서만 보이는 쓰기/미리보기 탭 */}
      <div className="write-tabs" role="tablist" aria-label="편집 화면">
        <button type="button" role="tab" id="write-tab-edit" aria-controls="write-pane-edit" aria-selected={tab === "edit"}
          onClick={() => setTab("edit")}>쓰기</button>
        <button type="button" role="tab" id="write-tab-preview" aria-controls="write-pane-preview" aria-selected={tab === "preview"}
          onClick={() => setTab("preview")}>미리보기</button>
      </div>

      <div className="write-panes">
        <section id="write-pane-edit" className={`write-pane${tab === "edit" ? "" : " is-hidden-mobile"}`} aria-label="편집">
          <EditorToolbar onInsert={insert} />
          {bodyMd.trim() === "" && (
            <label className="write-template">문서 틀
              <select value="" onChange={(e) => {
                const t = DOCUMENT_TEMPLATES.find((x) => x.id === e.target.value);
                if (t) setBodyMd(t.body);
              }}>
                <option value="">틀 선택…</option>
                {DOCUMENT_TEMPLATES.map((t) => <option key={t.id} value={t.id}>{t.label}</option>)}
              </select>
            </label>
          )}
          <textarea ref={bodyRef} className="write-body" aria-label="본문" value={bodyMd}
            onChange={(e) => setBodyMd(e.target.value)} spellCheck={false} />
        </section>
        <section id="write-pane-preview" className={`write-pane write-preview${tab === "preview" ? "" : " is-hidden-mobile"}`} aria-label="미리보기">
          <MarkdownView source={bodyMd} />
        </section>
      </div>
      </NotesSplit>

    </form>
  );
}
