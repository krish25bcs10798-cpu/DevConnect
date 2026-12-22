package com.devconnect.DevConnect.mapper;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.Skill;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Component
public class ProjectMapper {

    public Project toEntity(CreateProjectRequestDTO dto, Developer owner, List<Skill> techStack) {
        Project project = new Project();
        project.setProjectTitle(dto.getProjectTitle());
        project.setDescription(dto.getDescription());
        project.setOwner(owner);
        project.setGithubUrl(dto.getGithubUrl());
        project.setTechStack(techStack != null ? techStack : new ArrayList<>());
        project.setMembers(new ArrayList<>());
        return project;
    }

    public void applyFullUpdate(Project target, UpdateProjectRequestDTO dto, Developer owner, List<Skill> techStack) {
        target.setProjectTitle(dto.getProjectTitle());
        target.setDescription(dto.getDescription());
        target.setOwner(owner);
        target.setGithubUrl(dto.getGithubUrl());
        target.setTechStack(techStack != null ? techStack : new ArrayList<>());
    }

    public void applyPartialUpdate(
            Project target,
            PatchProjectRequestDTO dto,
            Developer resolvedOwner,
            List<Skill> resolvedTechStack,
            boolean updateTechStack) {

        if (dto.isFieldProvided("projectTitle")) {
            target.setProjectTitle(requireNonBlank(dto.getProjectTitle(), "projectTitle"));
        }
        if (dto.isFieldProvided("description")) {
            target.setDescription(requireNonBlank(dto.getDescription(), "description"));
        }
        if (dto.isFieldProvided("ownerId")) {
            if (resolvedOwner == null) {
                throw new BadRequestException("ownerId cannot be null");
            }
            target.setOwner(resolvedOwner);
        }
        if (dto.isFieldProvided("githubUrl")) {
            target.setGithubUrl(dto.getGithubUrl());
        }
        if (updateTechStack) {
            target.setTechStack(resolvedTechStack != null ? resolvedTechStack : new ArrayList<>());
        }
    }

    public ProjectResponseDTO toResponseDTO(Project project) {
        return ProjectResponseDTO.from(project);
    }

    public List<ProjectResponseDTO> toResponseDTOList(List<Project> projects) {
        return projects.stream()
                .map(ProjectResponseDTO::from)
                .toList();
    }

    private String requireNonBlank(String value, String fieldName) {
        if (!StringUtils.hasText(value)) {
            throw new BadRequestException(fieldName + " cannot be null or blank");
        }
        return value;
    }
}
