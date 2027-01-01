export const POST_STATUSES = {
  draft: { label: "정리 중", action: "정리 중으로", listTitle: "정리 중인 글", path: "/research/library/drafts" },
  done: { label: "정리 완료", action: "정리 완료", listTitle: "정리 완료한 글", path: "/research/library/done" },
  unused: { label: "사용 안 함", action: "사용 안 함으로", listTitle: "사용 안 함", path: "/research/library/unused" },
};

export function postListPath(status) {
  return POST_STATUSES[status]?.path ?? POST_STATUSES.done.path;
}
