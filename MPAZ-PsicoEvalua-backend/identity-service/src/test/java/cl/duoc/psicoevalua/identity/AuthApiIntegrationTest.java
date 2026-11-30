package cl.duoc.psicoevalua.identity;

import cl.duoc.psicoevalua.identity.repository.UserAccountRepository;
import cl.duoc.psicoevalua.identity.domain.UserAccount;
import cl.duoc.psicoevalua.identity.domain.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthApiIntegrationTest {

    private static final String EMAIL = "student@example.test";
    private static final String PASSWORD = "securePass123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserAccountRepository users;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanDatabase() {
        users.deleteAll();
    }

    @Test
    void registrationCreatesStudentWithBcryptAndIgnoresRequestedRole() throws Exception {
        mockMvc.perform(post("/api/v1/auth/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Student One",
                                  "email": "Student@Example.Test",
                                  "password": "securePass123",
                                  "role": "PSYCHOLOGIST"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.email").value("student@example.test"));

        var stored = users.findByEmail(EMAIL).orElseThrow();
        assertThat(stored.getPasswordHash()).isNotEqualTo(PASSWORD);
        assertThat(passwordEncoder.matches(PASSWORD, stored.getPasswordHash())).isTrue();
    }

    @Test
    void loginIssuesJwtAndMeReturnsOnlyAuthenticatedAccount() throws Exception {
        registerStudent();

        String loginJson = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"student@example.test","password":"securePass123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.role").value("STUDENT"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        java.util.regex.Matcher tokenMatcher =
                java.util.regex.Pattern.compile("\"accessToken\":\"([^\"]+)\"").matcher(loginJson);
        assertThat(tokenMatcher.find()).isTrue();
        String token = tokenMatcher.group(1);

        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(users.findByEmail(EMAIL).orElseThrow().getId()))
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.role").value("STUDENT"));
    }

    @Test
    void profileRequiresValidToken() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void studentsListIsRestrictedToPsychologists() throws Exception {
        registerStudent();
        String studentToken = loginToken(EMAIL, PASSWORD);

        mockMvc.perform(get("/api/v1/users/students")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        users.save(new UserAccount(
                "Psychologist One",
                "psychologist@example.test",
                passwordEncoder.encode(PASSWORD),
                UserRole.PSYCHOLOGIST));
        String psychologistToken = loginToken("psychologist@example.test", PASSWORD);

        mockMvc.perform(get("/api/v1/users/students")
                        .header("Authorization", "Bearer " + psychologistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value(EMAIL))
                .andExpect(jsonPath("$[0].role").value("STUDENT"));
    }

    @Test
    void loginUsesGenericErrorForUnknownAccountOrWrongPassword() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"missing@example.test","password":"wrongPass123"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    private void registerStudent() throws Exception {
        mockMvc.perform(post("/api/v1/auth/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Student One","email":"student@example.test","password":"securePass123"}
                                """))
                .andExpect(status().isCreated());
    }

    private String loginToken(String email, String password) throws Exception {
        String response = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        java.util.regex.Matcher matcher =
                java.util.regex.Pattern.compile("\"accessToken\":\"([^\"]+)\"").matcher(response);
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }
}
