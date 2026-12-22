package com.devconnect.DevConnect.service.Impl;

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
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import com.devconnect.DevConnect.service.SkillService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final SkillService skillService;
    private final ProjectMapper projectMapper;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository,
            SkillService skillService,
            ProjectMapper projectMapper) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.skillService = skillService;
        this.projectMapper = projectMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getAllProjects() {
        return projectMapper.toResponseDTOList(projectRepository.findAll());
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponseDTO getProjectById(Long id) {
        Project project = findProjectOrThrow(id);
        return projectMapper.toResponseDTO(project);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        if (!StringUtils.hasText(skill)) {
            throw new BadRequestException("skill query parameter must not be blank");
        }
        return projectMapper.toResponseDTOList(projectRepository.findProjectsBySkill(skill.trim()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResourceNotFoundException("Developer", "id", developerId);
        }
        return projectMapper.toResponseDTOList(projectRepository.findProjectsByDeveloperId(developerId));
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO dto) {
        Developer owner = findDeveloperOrThrow(dto.getOwnerId());
        if (projectRepository.existsByOwnerDeveloperIdAndProjectTitleIgnoreCase(
                owner.getDeveloperId(), dto.getProjectTitle())) {
            throw new DuplicateResourceException(
                    "Owner already has a project titled: " + dto.getProjectTitle());
        }

        List<Skill> techStack = skillService.resolveSkillsByIds(dto.getTechStackSkillIds());
        Project project = projectMapper.toEntity(dto, owner, techStack);
        project.setMembers(resolveProjectMembers(dto.getMembers(), project));

        Project saved = projectRepository.save(project);
        return projectMapper.toResponseDTO(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long id, UpdateProjectRequestDTO dto) {
        Project existing = findProjectOrThrow(id);
        Developer owner = findDeveloperOrThrow(dto.getOwnerId());

        if (projectRepository.existsByOwnerDeveloperIdAndProjectTitleIgnoreCaseAndProjectIdNot(
                owner.getDeveloperId(), dto.getProjectTitle(), id)) {
            throw new DuplicateResourceException(
                    "Owner already has another project titled: " + dto.getProjectTitle());
        }

        List<Skill> techStack = skillService.resolveSkillsByIds(dto.getTechStackSkillIds());
        projectMapper.applyFullUpdate(existing, dto, owner, techStack);

        replaceMembersSafely(existing, dto.getMembers());
        Project saved = projectRepository.save(existing);
        return projectMapper.toResponseDTO(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long id, PatchProjectRequestDTO dto) {
        Project existing = findProjectOrThrow(id);

        Developer resolvedOwner = existing.getOwner();
        if (dto.isFieldProvided("ownerId")) {
            if (dto.getOwnerId() == null) {
                throw new BadRequestException("ownerId cannot be null");
            }
            resolvedOwner = findDeveloperOrThrow(dto.getOwnerId());
        }

        String targetTitle = dto.isFieldProvided("projectTitle") && dto.getProjectTitle() != null
                ? dto.getProjectTitle()
                : existing.getProjectTitle();
        if (dto.isFieldProvided("projectTitle") || dto.isFieldProvided("ownerId")) {
            if (projectRepository.existsByOwnerDeveloperIdAndProjectTitleIgnoreCaseAndProjectIdNot(
                    resolvedOwner.getDeveloperId(), targetTitle, id)) {
                throw new DuplicateResourceException(
                        "Owner already has another project titled: " + targetTitle);
            }
        }

        boolean updateTechStack = dto.isFieldProvided("techStackSkillIds");
        List<Skill> resolvedTechStack = updateTechStack
                ? skillService.resolveSkillsByIds(dto.getTechStackSkillIds())
                : null;

        projectMapper.applyPartialUpdate(existing, dto, resolvedOwner, resolvedTechStack, updateTechStack);

        if (dto.isFieldProvided("members")) {
            replaceMembersSafely(existing, dto.getMembers());
        }

        Project saved = projectRepository.save(existing);
        return projectMapper.toResponseDTO(saved);
    }

    private Project findProjectOrThrow(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", id));
    }

    private Developer findDeveloperOrThrow(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "id", developerId));
    }

    private List<ProjectMember> resolveProjectMembers(
            List<ProjectMemberRequestDTO> memberRequests, Project project) {
        if (memberRequests == null || memberRequests.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> seenDeveloperIds = new HashSet<>();
        List<ProjectMember> resolved = new ArrayList<>(memberRequests.size());
        for (ProjectMemberRequestDTO req : memberRequests) {
            if (!seenDeveloperIds.add(req.getDeveloperId())) {
                throw new DuplicateResourceException(
                        "Duplicate member developerId in project request: " + req.getDeveloperId());
            }
            Developer memberDev = findDeveloperOrThrow(req.getDeveloperId());
            resolved.add(new ProjectMember(memberDev, project, req.getRole()));
        }
        return resolved;
    }

    private void replaceMembersSafely(Project existing, List<ProjectMemberRequestDTO> memberRequests) {
        // Flush orphan removals before inserting replacement members so the
        // unique constraint on (developer_id, project_id) is never violated.
        if (existing.getMembers() != null && !existing.getMembers().isEmpty()) {
            existing.getMembers().clear();
            projectRepository.saveAndFlush(existing);
        }
        existing.setMembers(resolveProjectMembers(memberRequests, existing));
    }
}
