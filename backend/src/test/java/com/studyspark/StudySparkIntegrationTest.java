package com.studyspark;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class StudySparkIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    static Path tempDb;

    static {
        try {
            tempDb = Files.createTempFile("studyspark-test-", ".db");
            tempDb.toFile().deleteOnExit();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tempDb.toAbsolutePath());
        registry.add("studyspark.ai.api-key", () -> "");
    }

    @Test
    void fullEndToEndWorkflow() throws Exception {
        // 1. Health check
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        // 2. Signup
        MvcResult signupRes = mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Achyuth Student",
                                "email", "achyuth@studyspark.test",
                                "password", "password123"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("achyuth@studyspark.test"))
                .andReturn();

        JsonNode signupJson = objectMapper.readTree(signupRes.getResponse().getContentAsString());
        String token = signupJson.get("token").asText();

        // 3. Create Subject
        MvcResult subjRes = mockMvc.perform(post("/api/subjects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Data Structures",
                                "code", "CS201",
                                "color", "#6C63FF"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Data Structures"))
                .andReturn();
        long subjectId = objectMapper.readTree(subjRes.getResponse().getContentAsString()).get("id").asLong();

        // 4. Create & Complete Task
        MvcResult taskRes = mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Implement AVL Tree",
                                "subjectId", subjectId,
                                "priority", "HIGH",
                                "category", "ASSIGNMENT"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long taskId = objectMapper.readTree(taskRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/tasks/" + taskId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Implement AVL Tree",
                                "status", "COMPLETED"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // 5. Create & Pin Note
        MvcResult noteRes = mockMvc.perform(post("/api/notes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "AVL Rotations",
                                "content", "LL, RR, LR, RL rotations"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long noteId = objectMapper.readTree(noteRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(patch("/api/notes/" + noteId + "/pin")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isPinned").value(1));

        // 6. Focus Session Start & Complete
        MvcResult focusRes = mockMvc.perform(post("/api/focus/start")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "subjectId", subjectId,
                                "plannedMinutes", 25,
                                "treeType", "OAK"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long focusId = objectMapper.readTree(focusRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/focus/" + focusId + "/complete")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "actualMinutes", 25,
                                "completed", true
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.treeStage").value("MATURE"));

        // 7. Dashboard reflects XP & completed tasks
        mockMvc.perform(get("/api/analytics/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedTasks").value(1))
                .andExpect(jsonPath("$.todayStudyMinutes").value(25));

        // 8. AI without key returns 503 configuration error
        mockMvc.perform(post("/api/ai/assistant")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("message", "Explain recursion"))))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("AI_API_KEY")));
    }
}
