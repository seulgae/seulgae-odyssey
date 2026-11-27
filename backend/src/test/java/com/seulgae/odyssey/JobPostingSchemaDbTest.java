package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * 채용 공고 테이블(V7)이 owner 역할 소유이고 앱 계정이 DML 권한을 갖는지, 지원 현황 변경이 적용됐는지 확인한다.
 *
 * @author seulgae
 * @version 1.0, 채용 공고
 * @see "V7__create_job_posting.sql"
 */
class JobPostingSchemaDbTest extends DbTestBase {

    @Test
    void jobPostingTablesOwnedWithAppDml() {
        assertThat(jdbc.queryForObject(
                "SELECT success FROM flyway_schema_history WHERE version = '7'", Boolean.class)).isTrue();
        for (String table : new String[] {"tb_odsy_job_posting", "tb_odsy_job_search_filter"}) {
            assertThat(jdbc.queryForObject(
                    "SELECT tableowner FROM pg_tables WHERE schemaname = 'odyssey' AND tablename = ?",
                    String.class, table)).as(table).isEqualTo("odyssey_dev_owner");
            assertThat(jdbc.queryForObject(
                    "SELECT has_table_privilege(current_user, 'odyssey.' || ?, 'SELECT,INSERT,UPDATE,DELETE')",
                    Boolean.class, table)).as(table).isTrue();
        }
        assertThat(count("SELECT count(*) FROM information_schema.columns WHERE table_schema = 'odyssey' "
                + "AND table_name = 'tb_odsy_job_application' AND column_name = 'job_posting_id'")).isEqualTo(1);
        assertThat(count("SELECT character_maximum_length FROM information_schema.columns WHERE table_schema = 'odyssey' "
                + "AND table_name = 'tb_odsy_job_application' AND column_name = 'position_title'")).isEqualTo(200);
    }
}
