-- 장애 과제가 어떤 개발 과제(정의서)를 바탕으로 만들어졌는지 연결한다. 원본 과제를 지워도 장애 과제는 남는다.
ALTER TABLE tb_odsy_dev_incident ADD COLUMN source_todo_id BIGINT;
ALTER TABLE tb_odsy_dev_incident
    ADD CONSTRAINT fk_odsy_dev_incident_source FOREIGN KEY (source_todo_id) REFERENCES tb_odsy_todo (todo_id) ON DELETE SET NULL;
CREATE INDEX ix_odsy_dev_incident_source ON tb_odsy_dev_incident (source_todo_id);
COMMENT ON COLUMN tb_odsy_dev_incident.source_todo_id IS '바탕이 된 개발 과제 (과제 정의서로 출제했을 때)';
