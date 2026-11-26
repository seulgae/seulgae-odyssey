-- 붙여넣기를 어느 화면(테이블)에서 했는지 기록한다. (화면별 전용 프롬프트로 바뀜)
-- V2 시점의 기존 행은 화면 구분이 없었으므로 NULL 을 허용한다.
ALTER TABLE tb_odsy_import_history ADD COLUMN target VARCHAR(20);
ALTER TABLE tb_odsy_import_history ADD CONSTRAINT ck_odsy_import_history_target
    CHECK (target IS NULL OR target IN ('TODO', 'STUDY', 'JOB_APPLICATION'));
COMMENT ON COLUMN tb_odsy_import_history.target IS '붙여넣기 대상: TODO / STUDY / JOB_APPLICATION';
