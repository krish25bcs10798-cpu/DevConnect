package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectMemberRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.mapper.ProjectMapper;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.Impl.ProjectServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectServiceImplTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private DeveloperRepository developerRepository;

    @Mock
    private SkillService skillService;

    private ProjectServiceImpl projectService;

    @BeforeEach
    void setUp() {
        projectService = new ProjectServiceImpl(
                projectRepository, developerRepository, skillService, new ProjectMapper());
    }

    private Developer dev(Long id, String name) {
        Developer d = new Developer(name, name.toLowerCase() + "@test.com", "+91987654321" + id);
        d.setDeveloperId(id);
        d.setBio("Bio");
        return d;
    }

    @Test
    void createProject_resolvesOwnerSkillsAndMembers() {
        Developer owner = dev(1L, "Alice");
        Developer member = dev(2L, "Bob");

        CreateProjectRequestDTO dto = new CreateProjectRequestDTO();
        dto.setProjectTitle("DevConnect");
        dto.setDescription("Platform");
        dto.setOwnerId(1L);
        dto.setTechStackSkillIds(List.of(10L));
        dto.setMembers(List.of(new ProjectMemberRequestDTO(2L, ProjectMemberRole.CONTRIBUTOR)));

        when(developerRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(developerRepository.findById(2L)).thenReturn(Optional.of(member));
        when(projectRepository.existsByOwnerDeveloperIdAndProjectTitleIgnoreCase(1L, "DevConnect"))
                .thenReturn(false);
        when(skillService.resolveSkillsByIds(List.of(10L)))
                .thenReturn(List.of(new Skill("Spring Boot", "Backend")));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> {
            Project saved = inv.getArgument(0);
            saved.setProjectId(100L);
            return saved;
        });

        ProjectResponseDTO response = projectService.createProject(dto);

        assertThat(response.getId()).isEqualTo(100L);
        assertThat(response.getOwner().getName()).isEqualTo("Alice");
        assertThat(response.getTechStack()).containsExactly("Spring Boot");
        assertThat(response.getMembers()).hasSize(1);
        assertThat(response.getMembers().get(0).getDeveloperId()).isEqualTo(2L);
    }

    @Test
    void createProject_duplicateMember_throwsConflict() {
        Developer owner = dev(1L, "Alice");
        Developer member = dev(2L, "Bob");
        when(developerRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(developerRepository.findById(2L)).thenReturn(Optional.of(member));
        when(projectRepository.existsByOwnerDeveloperIdAndProjectTitleIgnoreCase(1L, "DevConnect"))
                .thenReturn(false);
        when(skillService.resolveSkillsByIds(null)).thenReturn(List.of());

        CreateProjectRequestDTO dto = new CreateProjectRequestDTO();
        dto.setProjectTitle("DevConnect");
        dto.setDescription("Platform");
        dto.setOwnerId(1L);
        dto.setMembers(List.of(
                new ProjectMemberRequestDTO(2L, ProjectMemberRole.CONTRIBUTOR),
                new ProjectMemberRequestDTO(2L, ProjectMemberRole.ADMIN)
        ));

        assertThatThrownBy(() -> projectService.createProject(dto))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void getProjectsByDeveloperId_unknownDeveloper_throwsNotFound() {
        when(developerRepository.existsById(999L)).thenReturn(false);

        assertThatThrownBy(() -> projectService.getProjectsByDeveloperId(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void patchProject_preservesOmittedFieldsAndRejectsNullOwner() {
        Developer owner = dev(1L, "Alice");
        Project existing = new Project();
        existing.setProjectId(10L);
        existing.setProjectTitle("Old Title");
        existing.setDescription("Old Desc");
        existing.setOwner(owner);
        existing.setGithubUrl("https://github.com/old");
        existing.setTechStack(List.of(new Skill("Java", "Backend")));
        existing.setMembers(new ArrayList<>(List.of(new ProjectMember(owner, existing, ProjectMemberRole.OWNER))));

        when(projectRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(projectRepository.existsByOwnerDeveloperIdAndProjectTitleIgnoreCaseAndProjectIdNot(
                1L, "New Title", 10L)).thenReturn(false);
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        PatchProjectRequestDTO patch = new PatchProjectRequestDTO();
        patch.setProjectTitle("New Title");
        patch.setGithubUrl(null);

        ProjectResponseDTO result = projectService.updateProject(10L, patch);
        assertThat(result.getProjectTitle()).isEqualTo("New Title");
        assertThat(result.getDescription()).isEqualTo("Old Desc");
        assertThat(result.getGithubUrl()).isNull();
        assertThat(result.getTechStack()).containsExactly("Java");
        assertThat(result.getMembers()).hasSize(1);

        PatchProjectRequestDTO invalidPatch = new PatchProjectRequestDTO();
        invalidPatch.setOwnerId(null);
        assertThatThrownBy(() -> projectService.updateProject(10L, invalidPatch))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void replaceProject_put_updatesAllFields() {
        Developer owner = dev(1L, "Alice");
        Project existing = new Project();
        existing.setProjectId(10L);
        existing.setProjectTitle("Old Title");
        existing.setDescription("Old Desc");
        existing.setOwner(owner);
        existing.setGithubUrl("https://github.com/old");
        existing.setMembers(new ArrayList<>());

        when(projectRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(developerRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(projectRepository.existsByOwnerDeveloperIdAndProjectTitleIgnoreCaseAndProjectIdNot(
                1L, "Replaced Title", 10L)).thenReturn(false);
        when(skillService.resolveSkillsByIds(null)).thenReturn(List.of());
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateProjectRequestDTO put = new UpdateProjectRequestDTO();
        put.setProjectTitle("Replaced Title");
        put.setDescription("Replaced Desc");
        put.setOwnerId(1L);

        ProjectResponseDTO result = projectService.replaceProject(10L, put);
        assertThat(result.getProjectTitle()).isEqualTo("Replaced Title");
        assertThat(result.getGithubUrl()).isNull();
        assertThat(result.getTechStack()).isEmpty();
    }
}
