ALTER TABLE tb_odsy_todo
    ADD COLUMN development_assignment BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN start_date DATE,
    ADD CONSTRAINT ck_odsy_todo_date_range CHECK (start_date IS NULL OR
        (development_assignment AND due_date IS NOT NULL AND start_date <= due_date));

ALTER TABLE tb_odsy_import_history DROP CONSTRAINT ck_odsy_import_history_target;
ALTER TABLE tb_odsy_import_history ADD CONSTRAINT ck_odsy_import_history_target
    CHECK (target IN ('TODO', 'DEVELOPMENT', 'STUDY', 'JOB_APPLICATION'));
