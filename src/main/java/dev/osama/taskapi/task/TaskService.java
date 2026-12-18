package dev.osama.taskapi.task;

import java.util.UUID;

import dev.osama.taskapi.common.PageResponse;
import dev.osama.taskapi.common.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Every query is scoped to the owner. A task that belongs to someone else is reported as "not found",
 * so the API never confirms that another user's task exists.
 */
@Service
@Transactional(readOnly = true)
class TaskService {

	private final TaskRepository tasks;

	TaskService(TaskRepository tasks) {
		this.tasks = tasks;
	}

	PageResponse<TaskResponse> list(UUID ownerId, TaskStatus status, Pageable pageable) {
		Page<Task> page = status == null
				? tasks.findByOwnerId(ownerId, pageable)
				: tasks.findByOwnerIdAndStatus(ownerId, status, pageable);
		return PageResponse.of(page, TaskResponse::from);
	}

	TaskResponse get(UUID ownerId, UUID id) {
		return TaskResponse.from(find(ownerId, id));
	}

	@Transactional
	TaskResponse create(UUID ownerId, TaskRequest request) {
		TaskStatus status = request.status() != null ? request.status() : TaskStatus.TODO;
		Task task = new Task(ownerId, request.title(), request.description(), status, request.dueDate());
		return TaskResponse.from(tasks.saveAndFlush(task));
	}

	@Transactional
	TaskResponse update(UUID ownerId, UUID id, TaskRequest request) {
		Task task = find(ownerId, id);
		task.update(request.title(), request.description(), request.status(), request.dueDate());
		return TaskResponse.from(tasks.saveAndFlush(task));
	}

	@Transactional
	void delete(UUID ownerId, UUID id) {
		tasks.delete(find(ownerId, id));
	}

	private Task find(UUID ownerId, UUID id) {
		return tasks.findByIdAndOwnerId(id, ownerId)
				.orElseThrow(() -> new ResourceNotFoundException("Task", id));
	}
}
