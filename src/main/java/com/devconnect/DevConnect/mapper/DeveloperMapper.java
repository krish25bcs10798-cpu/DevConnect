package com.devconnect.DevConnect.mapper;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Component
public class DeveloperMapper {

    public Developer toEntity(CreateDeveloperRequestDTO dto, List<Skill> resolvedSkills) {
        Developer developer = new Developer();
        developer.setName(dto.getName());
        developer.setEmail(dto.getEmail());
        developer.setPhoneNumber(dto.getPhoneNumber());
        developer.setBio(dto.getBio());
        developer.setGitHubURL(dto.getGithubUrl());
        developer.setLinkedInURL(dto.getLinkedInUrl());
        developer.setYearsOfExperience(dto.getYearsOfExperience());
        developer.setSkills(resolvedSkills != null ? resolvedSkills : new ArrayList<>());
        return developer;
    }

    public void applyFullUpdate(Developer target, UpdateDeveloperRequestDTO dto, List<Skill> resolvedSkills) {
        target.setName(dto.getName());
        target.setEmail(dto.getEmail());
        target.setPhoneNumber(dto.getPhoneNumber());
        target.setBio(dto.getBio());
        target.setGitHubURL(dto.getGithubUrl());
        target.setLinkedInURL(dto.getLinkedInUrl());
        target.setYearsOfExperience(dto.getYearsOfExperience());
        target.setSkills(resolvedSkills != null ? resolvedSkills : new ArrayList<>());
    }

    public void applyPartialUpdate(
            Developer target,
            PatchDeveloperRequestDTO dto,
            List<Skill> resolvedSkills,
            boolean updateSkills) {

        if (dto.isFieldProvided("name")) {
            target.setName(requireNonBlank(dto.getName(), "name"));
        }
        if (dto.isFieldProvided("email")) {
            target.setEmail(requireNonBlank(dto.getEmail(), "email"));
        }
        if (dto.isFieldProvided("phoneNumber")) {
            target.setPhoneNumber(requireNonBlank(dto.getPhoneNumber(), "phoneNumber"));
        }
        if (dto.isFieldProvided("bio")) {
            target.setBio(requireNonBlank(dto.getBio(), "bio"));
        }
        if (dto.isFieldProvided("githubUrl")) {
            target.setGitHubURL(dto.getGithubUrl());
        }
        if (dto.isFieldProvided("linkedInUrl")) {
            target.setLinkedInURL(dto.getLinkedInUrl());
        }
        if (dto.isFieldProvided("yearsOfExperience")) {
            target.setYearsOfExperience(dto.getYearsOfExperience());
        }
        if (updateSkills) {
            target.setSkills(resolvedSkills != null ? resolvedSkills : new ArrayList<>());
        }
    }

    public DeveloperResponseDTO toResponseDTO(Developer developer) {
        return DeveloperResponseDTO.from(developer);
    }

    public List<DeveloperResponseDTO> toResponseDTOList(List<Developer> developers) {
        return developers.stream()
                .map(DeveloperResponseDTO::from)
                .toList();
    }

    private String requireNonBlank(String value, String fieldName) {
        if (!StringUtils.hasText(value)) {
            throw new BadRequestException(fieldName + " cannot be null or blank");
        }
        return value;
    }
}
