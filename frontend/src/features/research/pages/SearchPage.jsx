import { useState } from "react";
import { useNavigate } from "react-router-dom";
import usePageTitle from "../components/usePageTitle";
import { addRecent, isRecentOff, loadRecent, saveRecent, setRecentOff } from "../components/recentSearches";

/**
 * 검색 화면(폰 헤더의 돋보기로 들어옵니다). 위에 뒤로 버튼과 둥근 검색칸, 아래에 최근 검색어.
 * 검색하면 최근 검색어에 남기고 홈 검색 결과(/?q=)로 갑니다. 최근 검색어는 하나씩·전체 지우거나 저장을 끌 수 있습니다.
 *
 * @author 길태형
 * @version 1.0, 모바일 검색 화면
 */
export default function SearchPage() {
  usePageTitle("검색");
  const navigate = useNavigate();
  const [term, setTerm] = useState("");
  const [recent, setRecent] = useState(loadRecent);
  const [off, setOff] = useState(isRecentOff);

  const search = (value) => {
    const q = value.trim();
    if (!q) return;
    addRecent(q);
    navigate(`/research?q=${encodeURIComponent(q)}`);
  };

  const remove = (value) => {
    const next = recent.filter((v) => v !== value);
    saveRecent(next);
    setRecent(next);
  };

  const clearAll = () => { saveRecent([]); setRecent([]); };

  const toggleOff = () => { setRecentOff(!off); setOff(!off); };

  /* 앞 화면이 이 앱 안이면 그리로, 바로 들어왔으면 홈으로 */
  const back = () => (window.history.state?.idx > 0 ? navigate(-1) : navigate("/research"));

  return (
    <div className="search-page">
      <form className="search-page-bar" role="search" onSubmit={(e) => { e.preventDefault(); search(term); }}>
        <button type="button" className="search-page-back" aria-label="뒤로" onClick={back}>
          <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
            <path d="M15 4 7 12l8 8" />
          </svg>
        </button>
        <label className="search-page-field">
          <input type="search" aria-label="이 블로그에서 검색" placeholder="이 블로그에서 검색" autoFocus
            value={term} onChange={(e) => setTerm(e.target.value)} enterKeyHint="search" />
          <button type="submit" aria-label="검색">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" aria-hidden="true">
              <circle cx="11" cy="11" r="7" /><path d="m20 20-3.5-3.5" />
            </svg>
          </button>
        </label>
      </form>

      <section className="search-recent" aria-label="최근 검색어 영역">
        {off ? (
          <p className="search-recent-empty">최근 검색어 저장 기능이 꺼져 있습니다.</p>
        ) : recent.length === 0 ? (
          <p className="search-recent-empty">최근 검색어 내역이 없습니다.</p>
        ) : (
          <>
            <div className="search-recent-head">
              <h2>최근 검색어</h2>
              <button type="button" className="text-btn" onClick={clearAll}>전체 삭제</button>
            </div>
            <ul className="search-recent-list" aria-label="최근 검색어">
              {recent.map((v) => (
                <li key={v}>
                  <button type="button" className="search-recent-term" onClick={() => search(v)}>{v}</button>
                  <button type="button" className="search-recent-remove" aria-label={`${v} 지우기`} onClick={() => remove(v)}>×</button>
                </li>
              ))}
            </ul>
          </>
        )}
        <div className="search-recent-foot">
          <button type="button" className="text-btn" onClick={toggleOff}>{off ? "최근 검색어 켜기" : "최근 검색어 끄기"}</button>
        </div>
      </section>
    </div>
  );
}
