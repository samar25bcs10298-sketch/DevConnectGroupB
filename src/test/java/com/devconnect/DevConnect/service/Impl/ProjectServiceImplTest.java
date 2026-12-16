package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectMemberRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.MemberRole;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectStatus;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectServiceImplTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private DeveloperRepository developerRepository;

    @InjectMocks
    private ProjectServiceImpl projectService;

    @Test
    void createProject_resolvesOwnerAndMembers() {
        Developer owner = new Developer(1L, "Alice", "alice@example.com", "111");
        Developer member = new Developer(2L, "Bob", "bob@example.com", "222");

        CreateProjectRequestDTO request = new CreateProjectRequestDTO();
        request.setTitle("DevConnect");
        request.setDescription("Collaboration platform");
        request.setOwnerId(1L);
        request.setMembers(List.of(new ProjectMemberRequestDTO(2L, MemberRole.CONTRIBUTOR)));

        when(developerRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(developerRepository.findById(2L)).thenReturn(Optional.of(member));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> {
            Project saved = inv.getArgument(0);
            saved.setProjectId(5L);
            return saved;
        });

        ProjectResponseDTO response = projectService.createProject(request);
        assertNotNull(response);
        assertEquals(5L, response.getId());
        assertEquals(ProjectStatus.OPEN, response.getStatus());
        assertEquals("Alice", response.getOwnerName());
        assertEquals(1, response.getMembers().size());
        assertEquals("Bob", response.getMembers().get(0).getDeveloperName());
    }

    @Test
    void patchProject_preservesUntouchedFields() {
        Developer owner = new Developer(1L, "Alice", "alice@example.com", "111");
        Project existing = new Project();
        existing.setProjectId(5L);
        existing.setTitle("Old Title");
        existing.setDescription("Old Desc");
        existing.setStatus(ProjectStatus.OPEN);
        existing.setOwner(owner);

        PatchProjectRequestDTO patch = new PatchProjectRequestDTO();
        patch.setStatus(ProjectStatus.IN_PROGRESS);

        when(projectRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        ProjectResponseDTO response = projectService.updateProject(5L, patch);
        assertNotNull(response);
        assertEquals("Old Title", response.getTitle());
        assertEquals("Old Desc", response.getDescription());
        assertEquals(ProjectStatus.IN_PROGRESS, response.getStatus());
    }

    @Test
    void getProjectsByDeveloperId_returnsNullWhenDeveloperMissing() {
        when(developerRepository.existsById(404L)).thenReturn(false);
        assertNull(projectService.getProjectsByDeveloperId(404L));
    }
}
