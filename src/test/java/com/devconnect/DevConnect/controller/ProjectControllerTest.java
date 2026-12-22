package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.developer.DeveloperSummaryDTO;
import com.devconnect.DevConnect.dto.project.ProjectMemberResponseDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.GlobalExceptionHandler;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.service.ProjectService;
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

@WebMvcTest(ProjectController.class)
@Import(GlobalExceptionHandler.class)
class ProjectControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectService projectService;

    private ProjectResponseDTO sampleProject() {
        ProjectResponseDTO dto = new ProjectResponseDTO();
        dto.setId(10L);
        dto.setProjectTitle("DevConnect API");
        dto.setDescription("Developer collaboration platform");
        dto.setGithubUrl("https://github.com/devconnect/api");
        dto.setOwner(new DeveloperSummaryDTO(1L, "Alice Sharma", "alice@devconnect.io"));
        dto.setTechStack(List.of("Java", "PostgreSQL", "Spring Boot"));

        ProjectMemberResponseDTO member = new ProjectMemberResponseDTO();
        member.setDeveloperId(2L);
        member.setDeveloperName("Bob Verma");
        member.setRole(ProjectMemberRole.CONTRIBUTOR);
        member.setJoinedAt(LocalDateTime.of(2026, 1, 2, 12, 0));
        dto.setMembers(List.of(member));
        dto.setCreatedAt(LocalDateTime.of(2026, 1, 1, 10, 0));
        return dto;
    }

    @Test
    void createProject_returns201AndBoundedDto() throws Exception {
        when(projectService.createProject(any())).thenReturn(sampleProject());

        String payload = """
                {
                  "projectTitle": "DevConnect API",
                  "description": "Developer collaboration platform",
                  "ownerId": 1,
                  "githubUrl": "https://github.com/devconnect/api",
                  "techStackSkillIds": [1, 2, 3],
                  "members": [
                    { "developerId": 2, "role": "CONTRIBUTOR" }
                  ]
                }
                """;

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.owner.id").value(1))
                .andExpect(jsonPath("$.owner.projectsOwned").doesNotExist())
                .andExpect(jsonPath("$.members[0].role").value("CONTRIBUTOR"));
    }

    @Test
    void createProject_duplicateTitleForOwner_returns409() throws Exception {
        when(projectService.createProject(any()))
                .thenThrow(new DuplicateResourceException("Owner already has a project titled: DevConnect API"));

        String payload = """
                {
                  "projectTitle": "DevConnect API",
                  "description": "Developer collaboration platform",
                  "ownerId": 1
                }
                """;

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void getProjectById_unknownId_returns404() throws Exception {
        when(projectService.getProjectById(404L))
                .thenThrow(new ResourceNotFoundException("Project", "id", 404L));

        mockMvc.perform(get("/api/v1/projects/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void getProjectsBySkillAndDeveloperId_returns200And404ForUnknownDev() throws Exception {
        when(projectService.getProjectsBySkill("Java")).thenReturn(List.of(sampleProject()));
        when(projectService.getProjectsByDeveloperId(1L)).thenReturn(List.of(sampleProject()));
        when(projectService.getProjectsByDeveloperId(999L))
                .thenThrow(new ResourceNotFoundException("Developer", "id", 999L));

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "Java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].projectTitle").value("DevConnect API"));

        mockMvc.perform(get("/api/v1/projects/developers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));

        mockMvc.perform(get("/api/v1/projects/developers/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void replaceAndPatchProject_return200() throws Exception {
        ProjectResponseDTO updated = sampleProject();
        updated.setProjectTitle("DevConnect v2");
        when(projectService.replaceProject(eq(10L), any())).thenReturn(updated);
        when(projectService.updateProject(eq(10L), any())).thenReturn(updated);

        String putPayload = """
                {
                  "projectTitle": "DevConnect v2",
                  "description": "Updated description",
                  "ownerId": 1
                }
                """;

        mockMvc.perform(put("/api/v1/projects/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect v2"));

        mockMvc.perform(patch("/api/v1/projects/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectTitle\": \"DevConnect v2\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect v2"));
    }
}
