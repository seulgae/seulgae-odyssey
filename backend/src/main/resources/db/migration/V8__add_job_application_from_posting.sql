-- 공고에서 새로 만든 지원 현황인지 표시
-- 직접 넣어 둔 기록에 공고를 연결한 경우(false)는 체크를 풀어도 지우지 않고 연결만 끊는다.
ALTER TABLE tb_odsy_job_application ADD COLUMN created_from_posting BOOLEAN NOT NULL DEFAULT FALSE;
COMMENT ON COLUMN tb_odsy_job_application.created_from_posting IS '채용 공고에서 새로 만든 행이면 true (체크 해제 시 삭제 대상)';
