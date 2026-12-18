package dev.osama.taskapi.task;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body for create and update. On create a missing status means TODO; on update it leaves the status as it is. */
public record TaskRequest(
		@NotBlank @Size(max = 200) String title,
		@Size(max = 2000) String description,
		TaskStatus status,
		LocalDate dueDate) {
}
