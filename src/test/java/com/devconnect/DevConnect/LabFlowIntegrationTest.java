package com.devconnect.DevConnect;

import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class LabFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DeveloperRepository developerRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Test
    void developerAndProjectModulesPersistThroughDtoBoundaries() throws Exception {
        mockMvc.perform(get("/api/v1/skills"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(6)))
                .andExpect(jsonPath("$[?(@.name == 'Java')]").exists());

        String alice = """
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

        MvcResult createdAlice = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(alice))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Alice Sharma"))
                .andExpect(jsonPath("$.skills", hasSize(2)))
                .andExpect(jsonPath("$.phoneNumber").doesNotExist())
                .andExpect(jsonPath("$.createdAt").exists())
                .andReturn();

        long aliceId = ((Number) com.jayway.jsonpath.JsonPath.read(
                createdAlice.getResponse().getContentAsString(), "$.id")).longValue();
        assertThat(developerRepository.findById(aliceId)).isPresent();

        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(alice))
                .andExpect(status().isConflict());

        String bob = """
                {
                  "name": "Bob Verma",
                  "email": "bob@devconnect.io",
                  "phoneNumber": "+919876543211",
                  "bio": "Full-stack developer",
                  "githubUrl": "https://github.com/bob",
                  "yearsOfExperience": 2.0,
                  "skillIds": [1, 4]
                }
                """;
        MvcResult createdBob = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bob))
                .andExpect(status().isCreated())
                .andReturn();
        long bobId = ((Number) com.jayway.jsonpath.JsonPath.read(
                createdBob.getResponse().getContentAsString(), "$.id")).longValue();

        mockMvc.perform(get("/api/v1/developers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get("/api/v1/developers/{id}", aliceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("alice@devconnect.io"));

        mockMvc.perform(get("/api/v1/developers/99999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get("/api/v1/developers/search")
                        .param("skill", "Spring Boot")
                        .param("name", "alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Alice Sharma"));

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "cobol"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", empty()));

        mockMvc.perform(get("/api/v1/developers/search").param("skill", " "))
                .andExpect(status().isBadRequest());

        String putAlice = """
                {
                  "name": "Alice Sharma",
                  "email": "alice@devconnect.io",
                  "phoneNumber": "+919876543210",
                  "bio": "Senior Backend Engineer",
                  "githubUrl": "https://github.com/alice-dev",
                  "yearsOfExperience": 4.5,
                  "skillIds": [1]
                }
                """;
        mockMvc.perform(put("/api/v1/developers/{id}", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putAlice))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bio").value("Senior Backend Engineer"))
                .andExpect(jsonPath("$.githubUrl").value("https://github.com/alice-dev"))
                .andExpect(jsonPath("$.linkedinUrl").value(nullValue()))
                .andExpect(jsonPath("$.skills", hasSize(1)));

        mockMvc.perform(patch("/api/v1/developers/{id}", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bio\":\"Staff Backend Engineer\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bio").value("Staff Backend Engineer"))
                .andExpect(jsonPath("$.githubUrl").value("https://github.com/alice-dev"))
                .andExpect(jsonPath("$.yearsOfExperience").value(4.5))
                .andExpect(jsonPath("$.email").value("alice@devconnect.io"));

        mockMvc.perform(patch("/api/v1/developers/{id}", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":null}"))
                .andExpect(status().isBadRequest());

        String project = """
                {
                  "projectTitle": "DevConnect Platform",
                  "description": "Developer collaboration REST API",
                  "ownerId": %d,
                  "githubUrl": "https://github.com/devconnect/platform",
                  "techStackSkillIds": [1, 2],
                  "members": [
                    { "developerId": %d, "role": "CONTRIBUTOR" }
                  ]
                }
                """.formatted(aliceId, bobId);

        MvcResult createdProject = mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(project))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect Platform"))
                .andExpect(jsonPath("$.owner.id").value(aliceId))
                .andExpect(jsonPath("$.owner.skills").doesNotExist())
                .andExpect(jsonPath("$.members", hasSize(1)))
                .andExpect(jsonPath("$.members[0].role").value("CONTRIBUTOR"))
                .andExpect(jsonPath("$.techStack", hasSize(2)))
                .andReturn();

        long projectId = ((Number) com.jayway.jsonpath.JsonPath.read(
                createdProject.getResponse().getContentAsString(), "$.id")).longValue();
        assertThat(projectRepository.findById(projectId)).isPresent();

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(project))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/v1/projects/{id}", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Developer collaboration REST API"));

        mockMvc.perform(get("/api/v1/projects/99999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "spring boot"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(projectId));

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "haskell"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", empty()));

        mockMvc.perform(get("/api/v1/projects/developers/{id}", bobId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(projectId));

        mockMvc.perform(get("/api/v1/projects/developers/{id}", aliceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/v1/projects/developers/99999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/developers/{id}", aliceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeProjectCount").value(1));

        String putProject = """
                {
                  "projectTitle": "DevConnect Platform v2",
                  "description": "Updated collaboration platform",
                  "ownerId": %d,
                  "githubUrl": "https://github.com/devconnect/platform-v2",
                  "techStackSkillIds": [2],
                  "members": [
                    { "developerId": %d, "role": "ADMIN" }
                  ]
                }
                """.formatted(aliceId, bobId);

        mockMvc.perform(put("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putProject))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect Platform v2"))
                .andExpect(jsonPath("$.members[0].role").value("ADMIN"))
                .andExpect(jsonPath("$.techStack", hasSize(1)))
                .andExpect(jsonPath("$.techStack[0]").value("Spring Boot"));

        mockMvc.perform(patch("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Patched description\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Patched description"))
                .andExpect(jsonPath("$.projectTitle").value("DevConnect Platform v2"))
                .andExpect(jsonPath("$.githubUrl").value("https://github.com/devconnect/platform-v2"))
                .andExpect(jsonPath("$.members[0].role").value("ADMIN"))
                .andExpect(jsonPath("$.techStack[0]").value("Spring Boot"));

        assertThat(projectRepository.findById(projectId))
                .get()
                .extracting(p -> p.getDescription())
                .isEqualTo("Patched description");
    }
}
