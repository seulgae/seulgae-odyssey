export const TOOLS = [
  { id: "pen", label: "펜" },
  { id: "highlighter", label: "형광펜" },
  { id: "eraser", label: "지우개" },
];

export const COLORS = {
  pen: [
    { value: "#1f2328", label: "검정" },
    { value: "#e5484d", label: "빨강" },
    { value: "#0b6bcb", label: "파랑" },
    { value: "#2f9e44", label: "초록" },
  ],
  highlighter: [
    { value: "#ffd400", label: "노랑" },
    { value: "#7ee787", label: "연두" },
    { value: "#ff9bd2", label: "분홍" },
    { value: "#74c0fc", label: "하늘" },
  ],
};

export const WIDTHS = {
  pen: [{ value: 1.5, label: "가늘게" }, { value: 2.5, label: "보통" }, { value: 4, label: "굵게" }],
  highlighter: [{ value: 10, label: "가늘게" }, { value: 16, label: "보통" }, { value: 24, label: "굵게" }],
};

/** 처음 펜 설정. */
export const DEFAULT_PEN = { tool: "pen", color: COLORS.pen[1].value, width: WIDTHS.pen[1].value, allowTouch: false };
