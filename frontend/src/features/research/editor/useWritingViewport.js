import { useEffect } from "react";

/**
 * 글쓰기 화면용 화면 높이 맞춤. 화상 키보드가 열려 보이는 영역이 줄면 --vvh(보이는 높이, px)를 바꿔
 * 본문 입력 칸이 키보드 위에서 끝나게 하고, html[data-writing] 으로 좁은 화면에서 고정 헤더를 풉니다.
 *
 * @author 길태형
 * @version 1.0, 2단계 태블릿 글쓰기
 */
export default function useWritingViewport() {
  useEffect(() => {
    const root = document.documentElement;
    const vv = window.visualViewport;
    root.dataset.writing = "";
    const update = () => {
      if (vv) root.style.setProperty("--vvh", `${Math.round(vv.height)}px`);
    };
    update();
    vv?.addEventListener("resize", update);
    return () => {
      vv?.removeEventListener("resize", update);
      delete root.dataset.writing;
      root.style.removeProperty("--vvh");
    };
  }, []);
}
