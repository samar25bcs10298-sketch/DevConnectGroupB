package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectMemberRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.MemberRole;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectStatus;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;

    public ProjectServiceImpl(ProjectRepository projectRepository, DeveloperRepository developerRepository) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO requestDTO) {
        Developer owner = resolveDeveloper(requestDTO.getOwnerId(), "Owner developer not found");

        Project project = new Project();
        project.setTitle(requestDTO.getTitle());
        project.setDescription(requestDTO.getDescription());
        project.setStatus(requestDTO.getStatus() != null ? requestDTO.getStatus() : ProjectStatus.OPEN);
        project.setOwner(owner);
        replaceMembers(project, requestDTO.getMembers());

        Project saved = projectRepository.save(project);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getAllProjects() {
        return projectRepository.findAll()
                .stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponseDTO getProjectById(Long projectId) {
        return projectRepository.findById(projectId)
                .map(ProjectResponseDTO::from)
                .orElse(null);
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long projectId, UpdateProjectRequestDTO requestDTO) {
        Project existing = projectRepository.findById(projectId).orElse(null);
        if (existing == null) {
            return null;
        }

        Developer owner = resolveDeveloper(requestDTO.getOwnerId(), "Owner developer not found");

        existing.setTitle(requestDTO.getTitle());
        existing.setDescription(requestDTO.getDescription());
        existing.setStatus(requestDTO.getStatus() != null ? requestDTO.getStatus() : ProjectStatus.OPEN);
        existing.setOwner(owner);
        replaceMembers(existing, requestDTO.getMembers());

        Project saved = projectRepository.save(existing);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long projectId, PatchProjectRequestDTO requestDTO) {
        Project existing = projectRepository.findById(projectId).orElse(null);
        if (existing == null) {
            return null;
        }

        if (requestDTO.getTitle() != null) {
            existing.setTitle(requestDTO.getTitle());
        }
        if (requestDTO.getDescription() != null) {
            existing.setDescription(requestDTO.getDescription());
        }
        if (requestDTO.getStatus() != null) {
            existing.setStatus(requestDTO.getStatus());
        }
        if (requestDTO.getOwnerId() != null) {
            existing.setOwner(resolveDeveloper(requestDTO.getOwnerId(), "Owner developer not found"));
        }
        if (requestDTO.getMembers() != null) {
            replaceMembers(existing, requestDTO.getMembers());
        }

        Project saved = projectRepository.save(existing);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        return projectRepository.findProjectsBySkill(skill)
                .stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            return null;
        }
        return projectRepository.findProjectsByDeveloperId(developerId)
                .stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    private Developer resolveDeveloper(Long developerId, String notFoundMessage) {
        if (developerId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Developer ID is required");
        }
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, notFoundMessage));
    }

    private void replaceMembers(Project project, List<ProjectMemberRequestDTO> memberRequests) {
        if (project.getMembers() == null) {
            project.setMembers(new ArrayList<>());
        }

        if (memberRequests == null || memberRequests.isEmpty()) {
            project.getMembers().clear();
            return;
        }

        Set<Long> seenDeveloperIds = new HashSet<>();
        for (ProjectMemberRequestDTO memberRequest : memberRequests) {
            Long devId = memberRequest.getDeveloperId();
            if (!seenDeveloperIds.add(devId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Duplicate developer ID in project members: " + devId
                );
            }
        }

        // Remove members no longer present
        project.getMembers().removeIf(existingMember ->
                existingMember.getDeveloper() == null
                        || !seenDeveloperIds.contains(existingMember.getDeveloper().getDeveloperId()));

        // Update existing members or add new ones
        for (ProjectMemberRequestDTO memberRequest : memberRequests) {
            Long devId = memberRequest.getDeveloperId();
            MemberRole role = memberRequest.getMemberRole() != null
                    ? memberRequest.getMemberRole()
                    : MemberRole.CONTRIBUTOR;

            ProjectMember existingMember = project.getMembers().stream()
                    .filter(m -> m.getDeveloper() != null && m.getDeveloper().getDeveloperId().equals(devId))
                    .findFirst()
                    .orElse(null);

            if (existingMember != null) {
                existingMember.setMemberRole(role);
            } else {
                Developer memberDeveloper = resolveDeveloper(devId, "Member developer not found: " + devId);
                ProjectMember member = new ProjectMember();
                member.setProject(project);
                member.setDeveloper(memberDeveloper);
                member.setMemberRole(role);
                project.getMembers().add(member);
            }
        }
    }
}
