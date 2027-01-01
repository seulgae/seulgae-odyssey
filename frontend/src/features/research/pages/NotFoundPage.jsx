import { Link } from "react-router-dom";
import usePageTitle from "../components/usePageTitle";

export default function NotFoundPage() {
  usePageTitle("페이지를 찾을 수 없음");
  return (
    <div className="not-found">
      <h1>404</h1>
      <p>찾는 글이나 페이지가 없습니다.</p>
      <Link to="/research" className="pill-button">홈으로</Link>
    </div>
  );
}
