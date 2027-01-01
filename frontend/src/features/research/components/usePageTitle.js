import { useEffect } from "react";

const SITE_NAME = "슬개오디세이 · Seulgae Odyssey";

/** 브라우저 탭 제목을 "화면 제목 · 슬개 기술 연구소" 로 맞춥니다. title 이 없으면 사이트 이름만 씁니다. */
export default function usePageTitle(title) {
  useEffect(() => {
    document.title = title ? `${title} · ${SITE_NAME}` : SITE_NAME;
    return () => { document.title = SITE_NAME; };
  }, [title]);
}
