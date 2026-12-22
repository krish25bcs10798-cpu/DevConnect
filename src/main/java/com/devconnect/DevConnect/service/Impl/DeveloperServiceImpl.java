package com.devconnect.DevConnect.service.Impl;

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
import com.devconnect.DevConnect.service.DeveloperService;
import com.devconnect.DevConnect.service.SkillService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillService skillService;
    private final DeveloperMapper developerMapper;

    public DeveloperServiceImpl(
            DeveloperRepository developerRepository,
            SkillService skillService,
            DeveloperMapper developerMapper) {
        this.developerRepository = developerRepository;
        this.skillService = skillService;
        this.developerMapper = developerMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerMapper.toResponseDTOList(developerRepository.findAll());
    }

    @Override
    @Transactional(readOnly = true)
    public DeveloperResponseDTO getDeveloperById(Long developerId) {
        Developer developer = findDeveloperOrThrow(developerId);
        return developerMapper.toResponseDTO(developer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill, String name, int count) {
        if (!StringUtils.hasText(skill)) {
            throw new BadRequestException("skill query parameter must not be blank");
        }
        List<Developer> matched = StringUtils.hasText(name)
                ? developerRepository.getDeveloperBySkillAndName(skill.trim(), name.trim())
                : developerRepository.getDeveloperBySkill(skill.trim());

        if (count > 0 && matched.size() > count) {
            matched = matched.subList(0, count);
        }
        return developerMapper.toResponseDTOList(matched);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO createDeveloper(CreateDeveloperRequestDTO dto) {
        if (developerRepository.existsByEmailOrPhoneNumber(dto.getEmail(), dto.getPhoneNumber())) {
            throw new DuplicateResourceException(
                    "Developer already exists with the given email or phone number");
        }

        List<Skill> skills = skillService.resolveSkillsByIds(dto.getSkillIds());
        Developer newDeveloper = developerMapper.toEntity(dto, skills);
        Developer savedDeveloper = developerRepository.save(newDeveloper);
        return developerMapper.toResponseDTO(savedDeveloper);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long developerId, UpdateDeveloperRequestDTO dto) {
        Developer existing = findDeveloperOrThrow(developerId);

        validateUniqueContactForUpdate(developerId, dto.getEmail(), dto.getPhoneNumber());

        List<Skill> skills = skillService.resolveSkillsByIds(dto.getSkillIds());
        developerMapper.applyFullUpdate(existing, dto, skills);
        Developer saved = developerRepository.save(existing);
        return developerMapper.toResponseDTO(saved);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO patchDeveloper(Long developerId, PatchDeveloperRequestDTO dto) {
        Developer existing = findDeveloperOrThrow(developerId);

        String targetEmail = dto.isFieldProvided("email") && dto.getEmail() != null
                ? dto.getEmail()
                : existing.getEmail();
        String targetPhone = dto.isFieldProvided("phoneNumber") && dto.getPhoneNumber() != null
                ? dto.getPhoneNumber()
                : existing.getPhoneNumber();
        if (dto.isFieldProvided("email") || dto.isFieldProvided("phoneNumber")) {
            validateUniqueContactForUpdate(developerId, targetEmail, targetPhone);
        }

        boolean updateSkills = dto.isFieldProvided("skillIds");
        List<Skill> resolvedSkills = updateSkills
                ? skillService.resolveSkillsByIds(dto.getSkillIds())
                : null;

        developerMapper.applyPartialUpdate(existing, dto, resolvedSkills, updateSkills);
        Developer saved = developerRepository.save(existing);
        return developerMapper.toResponseDTO(saved);
    }

    private Developer findDeveloperOrThrow(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "id", developerId));
    }

    private void validateUniqueContactForUpdate(Long developerId, String email, String phoneNumber) {
        if (email != null && developerRepository.existsByEmailAndDeveloperIdNot(email, developerId)) {
            throw new DuplicateResourceException("Another developer already uses email: " + email);
        }
        if (phoneNumber != null && developerRepository.existsByPhoneNumberAndDeveloperIdNot(phoneNumber, developerId)) {
            throw new DuplicateResourceException(
                    "Another developer already uses phone number: " + phoneNumber);
        }
    }
}
