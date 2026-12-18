package dev.osama.taskapi.task;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface TaskRepository extends JpaRepository<Task, UUID> {

	Page<Task> findByOwnerId(UUID ownerId, Pageable pageable);

	Page<Task> findByOwnerIdAndStatus(UUID ownerId, TaskStatus status, Pageable pageable);

	Optional<Task> findByIdAndOwnerId(UUID id, UUID ownerId);
}
