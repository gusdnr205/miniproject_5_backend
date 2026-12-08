package com.aivle.bookapp.service;

import com.aivle.bookapp.config.JwtProvider;
import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:user-role-test", "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.show-sql=false"})
@Transactional
class UserRoleIntegrationTest {
    @Autowired UserRepository users;
    @Autowired UserService service;
    @Autowired JwtProvider tokens;
    @Autowired JsonMapper mapper;
    @Autowired @Qualifier("init") CommandLineRunner initializer;

    @Test void databaseRoleIsUsedForLoginAndToken() {
        assertThat(service.issueToken("admin", "admin1234").role()).isEqualTo("ADMIN");
        assertThat(service.issueToken("user", "user9876").role()).isEqualTo("USER");
        User reviewer = new User();
        reviewer.setId("reviewer"); reviewer.setPassword("test-password");
        reviewer.setUserNm("검토자"); reviewer.setRole("ADMIN");
        users.saveAndFlush(reviewer);
        var login = service.issueToken("reviewer", "test-password");
        assertThat(tokens.parseClaims(login.token()).get("role", String.class)).isEqualTo("ADMIN");
        User admin = users.findById("admin").orElseThrow();
        admin.setRole("USER"); users.saveAndFlush(admin);
        assertThat(service.issueToken("admin", "admin1234").role()).isEqualTo("USER");
    }

    @Test void requestCannotSetAdminRoleAndPersistenceRecordsTimestamps() {
        User request = mapper.readValue("{\"ID\":\"new-user\",\"USER_NM\":\"사용자\",\"PASSWORD\":\"test-password\",\"ROLE\":\"ADMIN\"}", User.class);
        assertThat(request.getRole()).isNotEqualTo("ADMIN");
        User saved = users.saveAndFlush(request);
        assertThat(saved.getRole()).isEqualTo("USER");
        var created = saved.getCreatedAt();
        assertThat(created).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
        saved.setUserNm("변경 이름"); users.flush();
        assertThat(saved.getCreatedAt()).isEqualTo(created);
        assertThat(saved.getUpdatedAt()).isAfterOrEqualTo(created);
    }

    @Test void initializerFillsLegacyNullRoles() throws Exception {
        User admin = users.findById("admin").orElseThrow();
        User user = users.findById("user").orElseThrow();
        admin.setRole(null); user.setRole(null); users.flush();
        initializer.run();
        assertThat(admin.getRole()).isEqualTo("ADMIN");
        assertThat(user.getRole()).isEqualTo("USER");
    }
}
