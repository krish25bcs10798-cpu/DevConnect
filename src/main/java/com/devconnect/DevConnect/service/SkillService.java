package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.skill.CreateSkillRequestDTO;
import com.devconnect.DevConnect.dto.skill.SkillResponseDTO;
import com.devconnect.DevConnect.model.Skill;

import java.util.List;

public interface SkillService {

    List<SkillResponseDTO> getAllSkills();

    SkillResponseDTO getSkillById(Long id);

    SkillResponseDTO createSkill(CreateSkillRequestDTO dto);

    List<Skill> resolveSkillsByIds(List<Long> skillIds);
}
