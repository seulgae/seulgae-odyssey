-- 로그인 세션 저장소 (Spring Session JDBC)
-- 세션을 서버 메모리가 아닌 DB 에 두어, 배포·재시작 후에도 로그인이 유지되게 한다.
-- 구조는 spring-session-jdbc 의 schema-postgresql.sql 과 같고, 테이블 이름만 프로젝트 규칙(tb_odsy_)에 맞췄다.
-- (spring.session.jdbc.table-name: tb_odsy_session → 속성 테이블은 이름 뒤에 _attributes 가 붙는다)

CREATE TABLE tb_odsy_session (
    primary_id            CHAR(36)     NOT NULL,
    session_id            CHAR(36)     NOT NULL,
    creation_time         BIGINT       NOT NULL,
    last_access_time      BIGINT       NOT NULL,
    max_inactive_interval INT          NOT NULL,
    expiry_time           BIGINT       NOT NULL,
    principal_name        VARCHAR(100),
    CONSTRAINT pk_odsy_session PRIMARY KEY (primary_id)
);
CREATE UNIQUE INDEX uk_odsy_session_session_id ON tb_odsy_session (session_id);
CREATE INDEX ix_odsy_session_expiry_time ON tb_odsy_session (expiry_time);
CREATE INDEX ix_odsy_session_principal_name ON tb_odsy_session (principal_name);

CREATE TABLE tb_odsy_session_attributes (
    session_primary_id CHAR(36)     NOT NULL,
    attribute_name     VARCHAR(200) NOT NULL,
    attribute_bytes    BYTEA        NOT NULL,
    CONSTRAINT pk_odsy_session_attributes PRIMARY KEY (session_primary_id, attribute_name),
    CONSTRAINT fk_odsy_session_attributes_session FOREIGN KEY (session_primary_id)
        REFERENCES tb_odsy_session (primary_id) ON DELETE CASCADE
);

COMMENT ON TABLE tb_odsy_session IS '로그인 세션 (Spring Session JDBC). 만료된 행은 애플리케이션이 주기적으로 지운다.';
COMMENT ON TABLE tb_odsy_session_attributes IS '세션 속성 (로그인 정보 등, Java 직렬화 바이트)';
