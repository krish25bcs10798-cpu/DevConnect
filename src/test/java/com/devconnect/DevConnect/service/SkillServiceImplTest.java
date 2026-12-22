package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.skill.CreateSkillRequestDTO;
import com.devconnect.DevConnect.dto.skill.SkillResponseDTO;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.Impl.SkillServiceImpl;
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
class SkillServiceImplTest {

    @Mock
    private SkillRepository skillRepository;

    private SkillServiceImpl skillService;

    @BeforeEach
    void setUp() {
        skillService = new SkillServiceImpl(skillRepository);
    }

    @Test
    void resolveSkillsByIds_deduplicatesAndThrowsOnMissing() {
        Skill java = new Skill("Java", "Backend");
        java.setId(1L);
        when(skillRepository.findById(1L)).thenReturn(Optional.of(java));
        when(skillRepository.findById(99L)).thenReturn(Optional.empty());

        List<Skill> resolved = skillService.resolveSkillsByIds(List.of(1L, 1L));
        assertThat(resolved).hasSize(1);
        assertThat(resolved.get(0).getName()).isEqualTo("Java");

        assertThatThrownBy(() -> skillService.resolveSkillsByIds(List.of(1L, 99L)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createSkill_duplicateName_throwsConflict() {
        CreateSkillRequestDTO dto = new CreateSkillRequestDTO();
        dto.setName("Java");
        dto.setCategory("Backend");

        when(skillRepository.existsByNameIgnoreCase("Java")).thenReturn(true);
        assertThatThrownBy(() -> skillService.createSkill(dto))
                .isInstanceOf(DuplicateResourceException.class);

        when(skillRepository.existsByNameIgnoreCase("Go")).thenReturn(false);
        when(skillRepository.save(any(Skill.class))).thenAnswer(inv -> {
            Skill s = inv.getArgument(0);
            s.setId(7L);
            return s;
        });

        dto.setName("Go");
        SkillResponseDTO created = skillService.createSkill(dto);
        assertThat(created.getId()).isEqualTo(7L);
        assertThat(created.getName()).isEqualTo("Go");
    }
}
