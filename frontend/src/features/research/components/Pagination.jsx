/** 쪽 번호 페이징. 현재 쪽 앞뒤 2쪽과 처음·끝을 보여 줍니다. page 는 0부터 셉니다. */
function pageNumbers(page, totalPages) {
  const set = new Set([0, totalPages - 1]);
  for (let p = page - 2; p <= page + 2; p += 1) if (p >= 0 && p < totalPages) set.add(p);
  const sorted = [...set].sort((a, b) => a - b);
  const result = [];
  sorted.forEach((p, i) => {
    if (i > 0 && p - sorted[i - 1] > 1) result.push(null);
    result.push(p);
  });
  return result;
}

export default function Pagination({ page, totalPages, onChange }) {
  if (totalPages <= 1) return null;
  return (
    <nav className="pagination" aria-label="페이지">
      <button type="button" className="page-btn" disabled={page === 0} onClick={() => onChange(page - 1)} aria-label="이전 페이지">‹</button>
      {pageNumbers(page, totalPages).map((p, i) => (p === null
        ? <span key={`gap-${i}`} className="page-gap" aria-hidden="true">…</span>
        : (
          <button type="button" key={p} className="page-btn" aria-current={p === page ? "page" : undefined}
            aria-label={`${p + 1} 페이지`} onClick={() => onChange(p)}>{p + 1}</button>
        )))}
      <button type="button" className="page-btn" disabled={page >= totalPages - 1} onClick={() => onChange(page + 1)} aria-label="다음 페이지">›</button>
    </nav>
  );
}
