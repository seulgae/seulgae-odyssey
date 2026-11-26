package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import javax.sql.DataSource;

import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.health.contributor.Status;
import org.springframework.boot.jdbc.health.DataSourceHealthIndicator;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.orm.jpa.EntityManagerFactoryInfo;
import org.springframework.test.context.ActiveProfiles;

/**
 * 실제 PostgreSQL(local 프로파일) 연결 검증. 읽기 전용 SQL(SELECT 1)만 실행한다.
 * 기본 test 태스크에서는 제외되며 `gradlew dbTest` 로만 실행된다.
 *
 * @author seulgae
 * @version 1.0, Phase 01 초기 환경 구성
 * @see "application-local.yml"
 */
@Tag("db")
@SpringBootTest
@ActiveProfiles("local")
class DatabaseConnectionTest {

    @Autowired
    private DataSource dataSource;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private SqlSessionFactory sqlSessionFactory;

    @Test
    void dataSourceIsHikariAndPostgres() throws Exception {
        assertThat(dataSource).isInstanceOf(HikariDataSource.class);
        try (Connection conn = dataSource.getConnection()) {
            assertThat(conn.getMetaData().getDatabaseProductName()).isEqualTo("PostgreSQL");
            assertThat(conn.getMetaData().getDatabaseMajorVersion()).isEqualTo(18);
            try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("SELECT 1")) {
                assertThat(rs.next()).isTrue();
                assertThat(rs.getInt(1)).isEqualTo(1);
            }
        }
    }

    @Test
    void connectsAsAppRoleWithoutDdlPrivilege() throws Exception {
        try (Connection conn = dataSource.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("""
                     SELECT current_user,
                            current_database(),
                            current_schema(),
                            has_schema_privilege('odyssey', 'CREATE'),
                            has_database_privilege(current_database(), 'CREATE'),
                            has_database_privilege(current_database(), 'TEMP'),
                            pg_has_role('odyssey_dev_owner', 'MEMBER')
                     """)) {
            assertThat(rs.next()).isTrue();
            assertThat(rs.getString(1)).isEqualTo("odyssey_dev_app");
            assertThat(rs.getString(2)).isEqualTo("odyssey_dev");
            assertThat(rs.getString(3)).isEqualTo("odyssey");   // Role 설정 search_path
            assertThat(rs.getBoolean(4)).isFalse();             // 스키마 DDL 불가
            assertThat(rs.getBoolean(5)).isFalse();             // DB에 스키마 생성 불가
            assertThat(rs.getBoolean(6)).isFalse();             // 임시 테이블 불가
            assertThat(rs.getBoolean(7)).isFalse();             // Owner 멤버십 없음
        }
    }

    @Test
    void jpaUsesSameDataSource() {
        DataSource jpaDataSource = ((EntityManagerFactoryInfo) entityManagerFactory).getDataSource();
        assertThat(jpaDataSource).isSameAs(dataSource);

        try (EntityManager em = entityManagerFactory.createEntityManager()) {
            Object result = em.createNativeQuery("SELECT 1").getSingleResult();
            assertThat(((Number) result).intValue()).isEqualTo(1);
        }
    }

    @Test
    void myBatisUsesSameDataSource() throws Exception {
        DataSource myBatisDataSource = sqlSessionFactory.getConfiguration().getEnvironment().getDataSource();
        assertThat(myBatisDataSource).isSameAs(dataSource);

        try (SqlSession session = sqlSessionFactory.openSession();
             Statement st = session.getConnection().createStatement();
             ResultSet rs = st.executeQuery("SELECT 1")) {
            assertThat(rs.next()).isTrue();
        }
    }

    @Test
    void dataSourceHealthIsUp() {
        DataSourceHealthIndicator indicator = new DataSourceHealthIndicator(dataSource, "SELECT 1");
        assertThat(indicator.health().getStatus()).isEqualTo(Status.UP);
    }
}
