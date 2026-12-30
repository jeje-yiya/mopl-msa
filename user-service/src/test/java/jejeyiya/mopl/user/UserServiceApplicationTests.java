package jejeyiya.mopl.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.Filter;
import jakarta.servlet.http.Cookie;
import jejeyiya.mopl.user.domain.auth.dto.response.JwtDto;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(properties = "MOPL_JWT_SECRET=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=")
class UserServiceApplicationTests {

    @Test
    void 애플리케이션_컨텍스트를_로드한다(ApplicationContext context) {
        assertThat(context.getBean(UserServiceApplication.class)).isNotNull();
    }

    @Test
    void 로그인에서_발급한_JWT로_보호된_API에_접근한다(WebApplicationContext context) throws Exception {
        MockMvc mvc = createMockMvc(context);

        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Bearer")));
        mvc.perform(get("/v3/api-docs").header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());

        String email = "bearer@example.com";
        createUser(mvc, email);
        Cookie csrf = getCsrfCookie(mvc);

        mvc.perform(loginRequest(csrf).param("username", email))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.exceptionName").value("INVALID_INPUT_VALUE"));
        mvc.perform(loginRequest(csrf).param("password", "example-password"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.exceptionName").value("INVALID_INPUT_VALUE"));
        mvc.perform(loginRequest(csrf)
                        .param("username", email)
                        .param("password", "wrong-password"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.exceptionName").value("AUTHENTICATION_FAILED"));

        JwtDto login = signIn(mvc, context.getBean(JsonMapper.class), csrf, email);

        mvc.perform(get("/v3/api-docs").header(HttpHeaders.AUTHORIZATION, "Bearer " + login.accessToken()))
                .andExpect(status().isOk());

        JwtDecoder decoder = context.getBean(JwtDecoder.class);
        JwtAuthenticationConverter converter = context.getBean(JwtAuthenticationConverter.class);
        assertThat(converter.convert(decoder.decode(login.accessToken())).getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .contains("ROLE_USER");
    }

    @Test
    void 같은_계정으로_다시_로그인하면_이전_토큰이_거절된다(WebApplicationContext context) throws Exception {
        MockMvc mvc = createMockMvc(context);
        JsonMapper jsonMapper = context.getBean(JsonMapper.class);
        String email = "relogin@example.com";
        createUser(mvc, email);

        JwtDto firstLogin = signIn(mvc, jsonMapper, getCsrfCookie(mvc), email);
        mvc.perform(get("/v3/api-docs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + firstLogin.accessToken()))
                .andExpect(status().isOk());

        JwtDto secondLogin = signIn(mvc, jsonMapper, getCsrfCookie(mvc), email);
        mvc.perform(get("/v3/api-docs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secondLogin.accessToken()))
                .andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + firstLogin.accessToken()))
                .andExpect(status().isUnauthorized());
    }

    private MockMvc createMockMvc(WebApplicationContext context) {
        Filter security = context.getBean("springSecurityFilterChain", Filter.class);
        return MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
    }

    private void createUser(MockMvc mvc, String email) throws Exception {
        mvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Test User","email":"%s","password":"example-password"}
                                """.formatted(email)))
                .andExpect(status().isCreated());
    }

    private Cookie getCsrfCookie(MockMvc mvc) throws Exception {
        Cookie csrf = mvc.perform(get("/api/auth/csrf-token"))
                .andExpect(status().isNoContent())
                .andReturn().getResponse().getCookie("XSRF-TOKEN");
        assertThat(csrf).isNotNull();
        return csrf;
    }

    private JwtDto signIn(MockMvc mvc, JsonMapper jsonMapper, Cookie csrf, String email) throws Exception {
        String loginResponse = mvc.perform(loginRequest(csrf)
                        .param("username", email)
                        .param("password", "example-password"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return jsonMapper.readValue(loginResponse, JwtDto.class);
    }

    private MockHttpServletRequestBuilder loginRequest(Cookie csrf) {
        return post("/api/auth/sign-in")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .cookie(csrf)
                .header("X-XSRF-TOKEN", csrf.getValue());
    }
}
