package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.skill.CreateSkillRequestDTO;
import com.devconnect.DevConnect.dto.skill.SkillResponseDTO;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.SkillService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class SkillServiceImpl implements SkillService {

    private final SkillRepository skillRepository;

    public SkillServiceImpl(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SkillResponseDTO> getAllSkills() {
        return skillRepository.findAll()
                .stream()
                .map(SkillResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public SkillResponseDTO getSkillById(Long id) {
        Skill skill = skillRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Skill", "id", id));
        return SkillResponseDTO.from(skill);
    }

    @Override
    @Transactional
    public SkillResponseDTO createSkill(CreateSkillRequestDTO dto) {
        String normalizedName = dto.getName().trim();
        if (skillRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new DuplicateResourceException("Skill already exists with name: " + normalizedName);
        }
        Skill skill = new Skill(normalizedName, dto.getCategory().trim());
        Skill saved = skillRepository.save(skill);
        return SkillResponseDTO.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Skill> resolveSkillsByIds(List<Long> skillIds) {
        if (skillIds == null || skillIds.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> uniqueIds = new LinkedHashSet<>(skillIds);
        List<Skill> skills = new ArrayList<>(uniqueIds.size());
        for (Long skillId : uniqueIds) {
            if (skillId == null) {
                throw new ResourceNotFoundException("Skill", "id", null);
            }
            Skill skill = skillRepository.findById(skillId)
                    .orElseThrow(() -> new ResourceNotFoundException("Skill", "id", skillId));
            skills.add(skill);
        }
        return skills;
    }
}
