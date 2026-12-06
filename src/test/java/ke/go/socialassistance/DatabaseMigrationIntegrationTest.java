package ke.go.socialassistance;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class DatabaseMigrationIntegrationTest {
    @Container
    static final MySQLContainer<?> MYSQL =
            new MySQLContainer<>("mysql:8.4")
                    .withDatabaseName("social_assistance_fund")
                    .withUsername("test")
                    .withPassword("test")
                    .withCommand(
                            "--log-bin-trust-function-creators=1"
                    );
    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
    }

    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    MockMvc mockMvc;

    @Test
    void flywayCreatesWorkflowAndIdempotencyTables() {
        Integer workflow = jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name='social_applications'", Integer.class);
        Integer keys = jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name='workflow_idempotency_keys'", Integer.class);
        assertThat(workflow).isEqualTo(1);
        assertThat(keys).isEqualTo(1);
    }

    @Test
    void unauthenticatedApplicationRequestReturns401() throws Exception {
        mockMvc.perform(get("/api/applications")).andExpect(status().isUnauthorized());
    }

    @Test
    void dataEntryOfficerCannotApprove() throws Exception {
        mockMvc.perform(post("/api/applications/1/workflow/approve").with(SecurityMockMvcRequestPostProcessors.user("entry").roles("DATA_ENTRY_OFFICER"))).andExpect(status().isForbidden());
    }

    @Test
    void auditEventsCannotBeUpdatedOrDeleted() {
        jdbc.update("INSERT INTO social_applications(status,creator_username,created_at,updated_at,version) VALUES ('DRAFT','integration-test',NOW(6),NOW(6),0)");
        Integer applicationId = jdbc.queryForObject("SELECT MAX(id) FROM social_applications", Integer.class);
        jdbc.update("INSERT INTO application_audit_events(application_id,event_type,actor_username,occurred_at) VALUES (?, 'CREATED','integration-test',NOW(6))", applicationId);
        Integer auditId = jdbc.queryForObject("SELECT MAX(id) FROM application_audit_events", Integer.class);
        assertThatThrownBy(() -> jdbc.update("UPDATE application_audit_events SET reason='tampered' WHERE id=?", auditId)).isInstanceOf(org.springframework.dao.DataAccessException.class);
        assertThatThrownBy(() -> jdbc.update("DELETE FROM application_audit_events WHERE id=?", auditId)).isInstanceOf(org.springframework.dao.DataAccessException.class);
    }
}
