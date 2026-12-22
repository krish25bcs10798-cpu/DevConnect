package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.GlobalExceptionHandler;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.service.DeveloperService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DeveloperController.class)
@Import(GlobalExceptionHandler.class)
class DeveloperControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DeveloperService developerService;

    private DeveloperResponseDTO sampleDeveloper() {
        DeveloperResponseDTO dto = new DeveloperResponseDTO();
        dto.setId(1L);
        dto.setName("Alice Sharma");
        dto.setEmail("alice@devconnect.io");
        dto.setBio("Backend Java developer");
        dto.setYearsOfExperience(3.5);
        dto.setGithubUrl("https://github.com/alice");
        dto.setLinkedinUrl("https://linkedin.com/in/alice");
        dto.setSkills(List.of("Java", "Spring Boot"));
        dto.setActiveProjectCount(1);
        dto.setCreatedAt(LocalDateTime.of(2026, 1, 1, 10, 0));
        dto.setUpdatedAt(LocalDateTime.of(2026, 1, 1, 10, 0));
        return dto;
    }

    @Test
    void createDeveloper_returns201AndResponseDto() throws Exception {
        when(developerService.createDeveloper(any())).thenReturn(sampleDeveloper());

        String payload = """
                {
                  "name": "Alice Sharma",
                  "email": "alice@devconnect.io",
                  "phoneNumber": "+919876543210",
                  "bio": "Backend Java developer",
                  "githubUrl": "https://github.com/alice",
                  "linkedInUrl": "https://linkedin.com/in/alice",
                  "yearsOfExperience": 3.5,
                  "skillIds": [1, 2]
                }
                """;

        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Alice Sharma"))
                .andExpect(jsonPath("$.skills[0]").value("Java"))
                .andExpect(jsonPath("$.phoneNumber").doesNotExist());
    }

    @Test
    void createDeveloper_duplicateEmailOrPhone_returns409() throws Exception {
        when(developerService.createDeveloper(any()))
                .thenThrow(new DuplicateResourceException("Developer already exists"));

        String payload = """
                {
                  "name": "Alice Sharma",
                  "email": "alice@devconnect.io",
                  "phoneNumber": "+919876543210",
                  "bio": "Backend Java developer",
                  "yearsOfExperience": 3.5
                }
                """;

        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void getAllDevelopers_returns200() throws Exception {
        when(developerService.getAllDevelopers()).thenReturn(List.of(sampleDeveloper()));

        mockMvc.perform(get("/api/v1/developers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].email").value("alice@devconnect.io"));
    }

    @Test
    void getDeveloperById_unknownId_returns404() throws Exception {
        when(developerService.getDeveloperById(999L))
                .thenThrow(new ResourceNotFoundException("Developer", "id", 999L));

        mockMvc.perform(get("/api/v1/developers/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void searchDevelopersBySkill_matchingAndNonmatching() throws Exception {
        when(developerService.getDevelopersBySkill("Java", null, 10))
                .thenReturn(List.of(sampleDeveloper()));
        when(developerService.getDevelopersBySkill("Rust", null, 10))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "Java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Alice Sharma"));

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "Rust"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void updateDeveloper_put_returns200() throws Exception {
        DeveloperResponseDTO updated = sampleDeveloper();
        updated.setName("Alice Updated");
        when(developerService.updateDeveloper(eq(1L), any())).thenReturn(updated);

        String payload = """
                {
                  "name": "Alice Updated",
                  "email": "alice@devconnect.io",
                  "phoneNumber": "+919876543210",
                  "bio": "Senior Java developer",
                  "yearsOfExperience": 5.0
                }
                """;

        mockMvc.perform(put("/api/v1/developers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice Updated"));
    }

    @Test
    void patchDeveloper_returns200AndRejectsExplicitNullOnRequiredField() throws Exception {
        DeveloperResponseDTO patched = sampleDeveloper();
        patched.setBio("Updated bio only");
        when(developerService.patchDeveloper(eq(1L), any())).thenReturn(patched);

        mockMvc.perform(patch("/api/v1/developers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bio\": \"Updated bio only\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bio").value("Updated bio only"));

        when(developerService.patchDeveloper(eq(1L), any()))
                .thenThrow(new BadRequestException("name cannot be null or blank"));

        mockMvc.perform(patch("/api/v1/developers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
