package com.example.RICE.repository;

import com.example.RICE.entity.Task;
import com.example.RICE.entity.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {
    List<Task> findAllByOrderByRankAsc();
    List<Task> findByStatusOrderByRankAsc(TaskStatus status);
}