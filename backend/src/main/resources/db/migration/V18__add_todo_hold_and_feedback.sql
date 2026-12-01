-- 할 일 보류(사유), 완료 내용, AI 피드백
ALTER TABLE tb_odsy_todo
    ADD COLUMN held            BOOLEAN       NOT NULL DEFAULT FALSE,
    ADD COLUMN hold_reason     VARCHAR(500),
    ADD COLUMN held_at         TIMESTAMPTZ,
    ADD COLUMN completion_note VARCHAR(2000),
    ADD COLUMN ai_feedback     TEXT,
    ADD COLUMN ai_feedback_at  TIMESTAMPTZ;
COMMENT ON COLUMN tb_odsy_todo.held IS '보류 여부 (완료하면 풀린다)';
COMMENT ON COLUMN tb_odsy_todo.hold_reason IS '보류 사유 (예: 다른 작업과 같이 해야 함)';
COMMENT ON COLUMN tb_odsy_todo.completion_note IS '완료 내용 (무엇을 어떻게 했는지)';
COMMENT ON COLUMN tb_odsy_todo.ai_feedback IS 'AI 가 완료 내용·보류 사유를 보고 준 피드백 (붙여넣은 결과)';
