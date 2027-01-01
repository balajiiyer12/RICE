package com.example.RICE.service;

import com.example.RICE.dto.TaskResponse;
import com.example.RICE.dto.UpdateTaskRequest;
import com.example.RICE.entity.Task;
import com.example.RICE.entity.TaskStatus;
import com.example.RICE.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository taskRepository;

    public List<TaskResponse> getPendingTasks() {
        return taskRepository.findByStatusOrderByRankAsc(TaskStatus.PENDING)
                .stream()
                .map(TaskResponse::from)
                .toList();
    }

    @Transactional
    public TaskResponse updateTask(UUID id, UpdateTaskRequest req) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Task not found with id: " + id
                ));

        if (req.title() != null) task.setTitle(req.title());
        if (req.problem() != null) task.setProblem(req.problem());
        if (req.solution() != null) task.setSolution(req.solution());
        if (req.reach() != null) task.setReach(req.reach());
        if (req.impact() != null) task.setImpact(req.impact());
        if (req.confidence() != null) task.setConfidence(req.confidence());
        if (req.effort() != null && req.effort() > 0) task.setEffort(req.effort());
        if (req.status() != null) task.setStatus(req.status());

        // Recalculate RICE score in case any RICE field changed
        double effort = task.getEffort() > 0 ? task.getEffort() : 1.0;
        double score = (task.getReach() * task.getImpact() * task.getConfidence()) / effort;
        task.setScore(Math.round(score * 100.0) / 100.0);

        taskRepository.save(task);
        rerankTasks();

        return TaskResponse.from(task);
    }

    @Transactional
    public void deleteTask(UUID id) {
        if (!taskRepository.existsById(id)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Task not found with id: " + id
            );
        }
        taskRepository.deleteById(id);
        rerankTasks();
    }

    public void rerankTasks() {
        List<Task> allTasks = taskRepository.findAll();

        List<Task> pending = allTasks.stream()
                .filter(t -> t.getStatus() == TaskStatus.PENDING)
                .sorted((a, b) -> Double.compare(b.getScore(), a.getScore()))
                .toList();

        for (int i = 0; i < pending.size(); i++) {
            pending.get(i).setRank(i + 1);
        }

        for (Task t : allTasks) {
            if (t.getStatus() != TaskStatus.PENDING) {
                t.setRank(0);
            }
        }

        taskRepository.saveAll(allTasks);
    }
}