/**
 * 지금으로부터 며칠 전인지 말로 바꿉니다. 오늘이면 "오늘", 하루 전이면 "어제", 그 밖에는 "n일 전".
 *
 * @author 길태형
 * @version 1.0, 글 정리 상태 추가
 */
export function formatDaysAgo(iso, now = new Date()) {
  const days = Math.floor((now.getTime() - new Date(iso).getTime()) / 86400000);
  if (days <= 0) return "오늘";
  if (days === 1) return "어제";
  return `${days}일 전`;
}

/** 2026-12-05T10:00:00+09:00 → 2026년 12월 5일 */
export function formatDate(value) {
  const date = new Date(value);
  return `${date.getFullYear()}년 ${date.getMonth() + 1}월 ${date.getDate()}일`;
}

/** 2026-12-05T10:00:00+09:00 → 2026.12.05 */
export function formatDotDate(value) {
  const date = new Date(value);
  const pad = (n) => String(n).padStart(2, "0");
  return `${date.getFullYear()}.${pad(date.getMonth() + 1)}.${pad(date.getDate())}`;
}
