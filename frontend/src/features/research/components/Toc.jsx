import { useEffect, useState } from "react";

/** 오른쪽 고정 목차. 화면에 보이는 제목을 강조합니다. */
export default function Toc({ headings }) {
  const [activeId, setActiveId] = useState(null);

  useEffect(() => {
    if (!headings.length || typeof IntersectionObserver === "undefined") return undefined;
    const observer = new IntersectionObserver((entries) => {
      const visible = entries.filter((e) => e.isIntersecting);
      if (visible.length) setActiveId(visible[0].target.id);
    }, { rootMargin: "0px 0px -70% 0px" });
    headings.forEach(({ id }) => {
      const element = document.getElementById(id);
      if (element) observer.observe(element);
    });
    return () => observer.disconnect();
  }, [headings]);

  if (!headings.length) return null;
  return (
    <nav className="toc" aria-label="목차">
      <ul>
        {headings.map(({ id, text, depth }) => (
          <li key={id} className={`depth-${depth}${activeId === id ? " active" : ""}`}>
            {/* 접는 목차(좁은 화면) 안에서 누르면 목차를 닫고 본문으로 갑니다 */}
            <a href={`#${id}`} onClick={(e) => e.currentTarget.closest("details")?.removeAttribute("open")}>{text}</a>
          </li>
        ))}
      </ul>
    </nav>
  );
}
