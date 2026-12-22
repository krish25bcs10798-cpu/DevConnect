package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.mapper.DeveloperMapper;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.service.Impl.DeveloperServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeveloperServiceImplTest {

    @Mock
    private DeveloperRepository developerRepository;

    @Mock
    private SkillService skillService;

    private DeveloperServiceImpl developerService;

    @BeforeEach
    void setUp() {
        developerService = new DeveloperServiceImpl(
                developerRepository, skillService, new DeveloperMapper());
    }

    private Developer existingDeveloper() {
        Developer dev = new Developer("Alice", "alice@test.com", "+919876543210");
        dev.setDeveloperId(1L);
        dev.setBio("Original bio");
        dev.setGitHubURL("https://github.com/alice");
        dev.setLinkedInURL("https://linkedin.com/in/alice");
        dev.setYearsOfExperience(3.0);
        dev.setSkills(List.of(new Skill("Java", "Backend")));
        return dev;
    }

    @Test
    void createDeveloper_persistsYearsOfExperienceAndSkills() {
        CreateDeveloperRequestDTO dto = new CreateDeveloperRequestDTO();
        dto.setName("Alice");
        dto.setEmail("alice@test.com");
        dto.setPhoneNumber("+919876543210");
        dto.setBio("Backend dev");
        dto.setYearsOfExperience(4.0);
        dto.setGithubUrl("https://github.com/alice");
        dto.setLinkedInUrl("https://linkedin.com/in/alice");
        dto.setSkillIds(List.of(1L));

        when(developerRepository.existsByEmailOrPhoneNumber(dto.getEmail(), dto.getPhoneNumber()))
                .thenReturn(false);
        when(skillService.resolveSkillsByIds(List.of(1L)))
                .thenReturn(List.of(new Skill("Java", "Backend")));
        when(developerRepository.save(any(Developer.class))).thenAnswer(inv -> {
            Developer saved = inv.getArgument(0);
            saved.setDeveloperId(1L);
            return saved;
        });

        DeveloperResponseDTO response = developerService.createDeveloper(dto);

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getYearsOfExperience()).isEqualTo(4.0);
        assertThat(response.getSkills()).containsExactly("Java");
        assertThat(response.getActiveProjectCount()).isZero();
    }

    @Test
    void createDeveloper_duplicateContact_throwsConflict() {
        CreateDeveloperRequestDTO dto = new CreateDeveloperRequestDTO();
        dto.setEmail("alice@test.com");
        dto.setPhoneNumber("+919876543210");

        when(developerRepository.existsByEmailOrPhoneNumber("alice@test.com", "+919876543210"))
                .thenReturn(true);

        assertThatThrownBy(() -> developerService.createDeveloper(dto))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void patchDeveloper_preservesOmittedFieldsAndClearsExplicitNullableFields() {
        Developer existing = existingDeveloper();
        when(developerRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(developerRepository.save(any(Developer.class))).thenAnswer(inv -> inv.getArgument(0));

        PatchDeveloperRequestDTO patch = new PatchDeveloperRequestDTO();
        patch.setBio("Updated bio");
        patch.setGithubUrl(null); // explicit null clears nullable field

        DeveloperResponseDTO response = developerService.patchDeveloper(1L, patch);

        assertThat(response.getName()).isEqualTo("Alice");
        assertThat(response.getEmail()).isEqualTo("alice@test.com");
        assertThat(response.getBio()).isEqualTo("Updated bio");
        assertThat(response.getGithubUrl()).isNull();
        assertThat(response.getLinkedinUrl()).isEqualTo("https://linkedin.com/in/alice");
        assertThat(response.getSkills()).containsExactly("Java");
    }

    @Test
    void patchDeveloper_explicitNullOnRequiredField_throwsBadRequest() {
        Developer existing = existingDeveloper();
        when(developerRepository.findById(1L)).thenReturn(Optional.of(existing));

        PatchDeveloperRequestDTO patch = new PatchDeveloperRequestDTO();
        patch.setName(null);

        assertThatThrownBy(() -> developerService.patchDeveloper(1L, patch))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void updateDeveloper_put_replacesAllFieldsAndChecksUnknownId() {
        when(developerRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> developerService.updateDeveloper(99L, new UpdateDeveloperRequestDTO()))
                .isInstanceOf(ResourceNotFoundException.class);

        Developer existing = existingDeveloper();
        when(developerRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(developerRepository.existsByEmailAndDeveloperIdNot("new@test.com", 1L)).thenReturn(false);
        when(developerRepository.existsByPhoneNumberAndDeveloperIdNot("+919876543211", 1L)).thenReturn(false);
        when(skillService.resolveSkillsByIds(null)).thenReturn(List.of());
        when(developerRepository.save(any(Developer.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateDeveloperRequestDTO put = new UpdateDeveloperRequestDTO();
        put.setName("Alice New");
        put.setEmail("new@test.com");
        put.setPhoneNumber("+919876543211");
        put.setBio("New bio");

        DeveloperResponseDTO result = developerService.updateDeveloper(1L, put);

        assertThat(result.getName()).isEqualTo("Alice New");
        assertThat(result.getGithubUrl()).isNull();
        assertThat(result.getSkills()).isEmpty();
    }
}
