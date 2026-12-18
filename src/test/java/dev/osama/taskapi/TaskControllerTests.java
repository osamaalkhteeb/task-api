package dev.osama.taskapi;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class TaskControllerTests extends IntegrationTest {

	@Test
	void create_returns201WithLocationAndDefaultsToTodo() throws Exception {
		String bearer = registerAndGetBearer();

		mockMvc.perform(post("/api/tasks").header("Authorization", bearer)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"title": "Write the README", "dueDate": "2027-01-15"}"""))
				.andExpect(status().isCreated())
				.andExpect(header().exists("Location"))
				.andExpect(jsonPath("$.id").isNotEmpty())
				.andExpect(jsonPath("$.title").value("Write the README"))
				.andExpect(jsonPath("$.status").value("TODO"))
				.andExpect(jsonPath("$.dueDate").value("2027-01-15"))
				.andExpect(jsonPath("$.createdAt").isNotEmpty());
	}

	@Test
	void create_rejectsBlankTitleAndUnknownStatus() throws Exception {
		String bearer = registerAndGetBearer();

		mockMvc.perform(post("/api/tasks").header("Authorization", bearer)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"title": "   "}"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.title").exists());

		mockMvc.perform(post("/api/tasks").header("Authorization", bearer)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"title": "ok", "status": "ARCHIVED"}"""))
				.andExpect(status().isBadRequest());
	}

	@Test
	void fullLifecycle_createReadUpdateDelete() throws Exception {
		String bearer = registerAndGetBearer();
		String id = createTask(bearer, "Draft proposal", "TODO");

		mockMvc.perform(get("/api/tasks/" + id).header("Authorization", bearer))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Draft proposal"));

		// Status omitted: the task keeps IN_PROGRESS from the first update, then DONE is set explicitly.
		mockMvc.perform(put("/api/tasks/" + id).header("Authorization", bearer)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"title": "Draft proposal v2", "status": "IN_PROGRESS"}"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("IN_PROGRESS"));

		mockMvc.perform(put("/api/tasks/" + id).header("Authorization", bearer)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"title": "Draft proposal v3", "description": "sent"}"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Draft proposal v3"))
				.andExpect(jsonPath("$.description").value("sent"))
				.andExpect(jsonPath("$.status").value("IN_PROGRESS"));

		mockMvc.perform(delete("/api/tasks/" + id).header("Authorization", bearer))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/tasks/" + id).header("Authorization", bearer))
				.andExpect(status().isNotFound());
	}

	@Test
	void anotherUsersTask_looksLikeItDoesNotExist() throws Exception {
		String owner = registerAndGetBearer();
		String intruder = registerAndGetBearer();
		String id = createTask(owner, "Private", "TODO");

		mockMvc.perform(get("/api/tasks/" + id).header("Authorization", intruder))
				.andExpect(status().isNotFound());
		mockMvc.perform(put("/api/tasks/" + id).header("Authorization", intruder)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"title": "hijacked"}"""))
				.andExpect(status().isNotFound());
		mockMvc.perform(delete("/api/tasks/" + id).header("Authorization", intruder))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/api/tasks/" + id).header("Authorization", owner))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Private"));
	}

	@Test
	void list_onlyShowsOwnTasks_filtersByStatus_andPages() throws Exception {
		String bearer = registerAndGetBearer();
		String other = registerAndGetBearer();
		createTask(bearer, "a", "TODO");
		createTask(bearer, "b", "DONE");
		createTask(bearer, "c", "DONE");
		createTask(other, "not mine", "DONE");

		mockMvc.perform(get("/api/tasks").header("Authorization", bearer))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(3));

		mockMvc.perform(get("/api/tasks").param("status", "DONE").header("Authorization", bearer))
				.andExpect(jsonPath("$.totalElements").value(2));

		mockMvc.perform(get("/api/tasks").param("size", "2").param("page", "1")
						.param("sort", "title,asc").header("Authorization", bearer))
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].title").value("c"))
				.andExpect(jsonPath("$.page").value(1))
				.andExpect(jsonPath("$.totalPages").value(2));
	}

	@Test
	void list_capsPageSizeAndRejectsUnknownSortField() throws Exception {
		String bearer = registerAndGetBearer();

		mockMvc.perform(get("/api/tasks").param("size", "5000").header("Authorization", bearer))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.size").value(100));

		mockMvc.perform(get("/api/tasks").param("sort", "passwordHash").header("Authorization", bearer))
				.andExpect(status().isBadRequest());
	}

	@Test
	void get_withMalformedId_returns400() throws Exception {
		String bearer = registerAndGetBearer();
		mockMvc.perform(get("/api/tasks/not-a-uuid").header("Authorization", bearer))
				.andExpect(status().isBadRequest());
	}

	private String createTask(String bearer, String title, String status) throws Exception {
		String body = mockMvc.perform(post("/api/tasks").header("Authorization", bearer)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json("""
								{"title": "%s", "status": "%s"}""", title, status)))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		return JsonPath.read(body, "$.id");
	}
}
