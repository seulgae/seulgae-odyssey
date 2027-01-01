import ReactMarkdown from "react-markdown";
import remarkGfm from "remark-gfm";
import rehypeSlug from "rehype-slug";
import rehypeHighlight from "rehype-highlight";
import { Link } from "react-router-dom";
import remarkCallout from "./remarkCallout";
import remarkDetails from "./remarkDetails";
import rehypeBlockAnchors from "../notes/blockAnchors.js";

/** 사이트 안 링크(/로 시작)는 새로고침 없이 이동하고, 바깥 링크는 새 탭으로 엽니다. */
function MarkdownLink({ href = "", children, node: _node, ...rest }) {
  void _node;
  if (href.startsWith("/posts/")) return <Link to={`/research${href.slice(6)}`}>{children}</Link>;
  if (href.startsWith("/research/")) return <Link to={href}>{children}</Link>;
  if (href.startsWith("#")) return <a href={href} {...rest}>{children}</a>;
  return <a href={href} target="_blank" rel="noreferrer noopener" {...rest}>{children}</a>;
}

/**
 * 표는 가로로 넘칠 때 본문 대신 이 상자 안에서만 밀리게 감쌉니다(폰·세로 태블릿).
 *
 * @author 길태형
 * @version 1.0, 2단계 태블릿 읽기
 */
function ScrollableTable({ node: _node, ...props }) {
  void _node;
  return <div className="table-wrap" tabIndex={0} role="region" aria-label="표"><table {...props} /></div>;
}

/** markdown 본문. 제목에는 목차용 id 를 붙입니다. HTML 태그는 렌더링하지 않습니다. `> [!NOTE]` 인용은 콜아웃으로 그립니다. */
const REHYPE = [rehypeSlug, rehypeHighlight];
const REHYPE_WITH_ANCHORS = [...REHYPE, rehypeBlockAnchors];

/* anchors: 필기를 붙일 블록에 data-block-index·data-block-hash 를 답니다(글 상세·필기 보며 수정) */
export default function MarkdownView({ source, anchors = false }) {
  return (
    <div className="markdown-body">
      <ReactMarkdown remarkPlugins={[remarkGfm, remarkCallout, remarkDetails]} rehypePlugins={anchors ? REHYPE_WITH_ANCHORS : REHYPE}
        components={{ a: MarkdownLink, table: ScrollableTable }}>
        {source}
      </ReactMarkdown>
    </div>
  );
}
