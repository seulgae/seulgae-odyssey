ALTER TABLE tb_odsy_job_application
    ADD COLUMN resume_viewed_date DATE;

COMMENT ON COLUMN tb_odsy_job_application.resume_viewed_date IS '이력서 열람일, 미열람 또는 미기록이면 NULL';
