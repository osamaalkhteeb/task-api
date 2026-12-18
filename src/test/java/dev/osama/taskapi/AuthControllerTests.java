package dev.osama.taskapi;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class AuthControllerTests extends IntegrationTest {

	@Test
	void register_createsAccountAndReturnsToken() throws Exception {
		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(json("""
								{"email": "%s", "password": "%s"}""", uniqueEmail(), PASSWORD)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.accessToken").isNotEmpty())
				.andExpect(jsonPath("$.tokenType").value("Bearer"))
				.andExpect(jsonPath("$.expiresInSeconds").value(3600));
	}

	@Test
	void register_treatsEmailCaseInsensitively() throws Exception {
		String email = uniqueEmail();
		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(json("""
								{"email": "%s", "password": "%s"}""", email, PASSWORD)))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(json("""
								{"email": "%s", "password": "%s"}""", email.toUpperCase(), PASSWORD)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("This email is already registered"));

		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(json("""
								{"email": "%s", "password": "%s"}""", email.toUpperCase(), PASSWORD)))
				.andExpect(status().isOk());
	}

	@Test
	void register_rejectsInvalidInputWithFieldErrors() throws Exception {
		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email": "not-an-email", "password": "short"}"""))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errors.email").exists())
				.andExpect(jsonPath("$.errors.password").exists());
	}

	@Test
	void register_rejectsMalformedJson() throws Exception {
		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{not json"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void login_returnsTokenForCorrectPassword() throws Exception {
		String email = uniqueEmail();
		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(json("""
								{"email": "%s", "password": "%s"}""", email, PASSWORD)))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(json("""
								{"email": "%s", "password": "%s"}""", email, PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isNotEmpty());
	}

	@Test
	void login_wrongPasswordAndUnknownEmailGiveTheSameAnswer() throws Exception {
		String email = uniqueEmail();
		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(json("""
								{"email": "%s", "password": "%s"}""", email, PASSWORD)))
				.andExpect(status().isCreated());

		String wrongPassword = mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(json("""
								{"email": "%s", "password": "wrong-password"}""", email)))
				.andExpect(status().isUnauthorized())
				.andReturn().getResponse().getContentAsString();

		String unknownEmail = mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(json("""
								{"email": "%s", "password": "%s"}""", uniqueEmail(), PASSWORD)))
				.andExpect(status().isUnauthorized())
				.andReturn().getResponse().getContentAsString();

		org.assertj.core.api.Assertions.assertThat(wrongPassword).isEqualTo(unknownEmail);
	}

	@Test
	void protectedEndpoint_withoutToken_returns401() throws Exception {
		mockMvc.perform(get("/api/tasks")).andExpect(status().isUnauthorized());
	}

	@Test
	void protectedEndpoint_withGarbageToken_returns401() throws Exception {
		mockMvc.perform(get("/api/tasks").header("Authorization", "Bearer not.a.token"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void healthAndDocsArePublic() throws Exception {
		mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("/api/tasks")))
				.andExpect(content().string(not(containsString("passwordHash"))));
	}
}
