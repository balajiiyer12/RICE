package com.example.RICE.service;

import com.example.RICE.dto.ExtractedTaskDto;
import com.example.RICE.dto.TaskResponse;
import com.example.RICE.entity.Task;
import com.example.RICE.entity.TaskStatus;
import com.example.RICE.entity.User;
import com.example.RICE.repository.TaskRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ExtractionService {

    private final ObjectMapper objectMapper;
    private final TaskRepository taskRepository;
    private final RestClient restClient = RestClient.create();

    @Value("${spring.ai.google.genai.api-key}")
    private String apiKey;

    @Value("${spring.ai.google.genai.chat.model}")
    private String model;

    private void rerankTasks() {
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

    @Transactional
    public TaskResponse extractAndSave(String rawText, User currentUser) {
        // 1. Call Gemini to extract ONE task
        ExtractedTaskDto extracted = callGemini(rawText);

        // 2. Guard against invalid effort (prevents divide-by-zero)
        double effort = extracted.effort() > 0 ? extracted.effort() : 1.0;

        // 3. Calculate RICE score: (Reach * Impact * Confidence) / Effort
        double score = (extracted.reach() * extracted.impact() * extracted.confidence()) / effort;
        score = Math.round(score * 100.0) / 100.0; // round to 2 decimal places

        // 4. Build and save the Task to DB
        Task task = Task.builder()
                .createdBy(currentUser)
                .title(extracted.title())
                .problem(extracted.problem())
                .solution(extracted.solution())
                .reach(extracted.reach())
                .impact(extracted.impact())
                .confidence(extracted.confidence())
                .effort(effort)
                .score(score)
                .rank(0) // updated immediately below
                .status(TaskStatus.PENDING)
                .build();

        Task saved = taskRepository.save(task);

        // 5. Re-rank all tasks by score descending (highest score = rank 1)
        // 5. Re-rank only PENDING tasks; set non-PENDING (DONE) tasks to rank 0
        rerankTasks();

        // 6. Return the saved task response (with updated rank)
        return TaskResponse.from(saved);
    }

    private ExtractedTaskDto callGemini(String rawText) {
        String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                + model + ":generateContent?key=" + apiKey;

        String prompt = """
            Extract a single product task from the text below and estimate its RICE scores.
            Ignore multiple items—focus only on the primary task.
            Return ONLY valid JSON with these exact keys:
            - "title": short task title (string)
            - "problem": core user or business problem (string)
            - "solution": proposed solution (string)
            - "reach": estimated users impacted per quarter (integer >= 1)
            - "impact": one of 0.25, 0.5, 1.0, 2.0, 3.0
            - "confidence": percentage between 0.0 and 1.0 (e.g. 0.8 for 80%%)
            - "effort": person-months (number > 0)

            Text:
            %s
            """.formatted(rawText);

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(Map.of("text", prompt)))
                ),
                "generationConfig", Map.of(
                        "temperature", 0.2,
                        "responseMimeType", "application/json"
                )
        );

        try {
            String rawResponse = restClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(rawResponse);
            String jsonText = root.path("candidates")
                    .get(0)
                    .path("content")
                    .path("parts")
                    .get(0)
                    .path("text")
                    .asText();

            return objectMapper.readValue(jsonText, ExtractedTaskDto.class);
        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Failed to extract task from Gemini API: " + e.getMessage()
            );
        }
    }
}