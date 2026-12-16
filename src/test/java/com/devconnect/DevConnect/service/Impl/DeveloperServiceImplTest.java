package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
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
class DeveloperServiceImplTest {

    @Mock
    private DeveloperRepository developerRepository;

    @Mock
    private SkillRepository skillRepository;

    @InjectMocks
    private DeveloperServiceImpl developerService;

    @Test
    void addDeveloper_createsAndReturnsDTO() {
        CreateDeveloperRequestDTO request = new CreateDeveloperRequestDTO(
                "Alice", "alice@example.com", "9999999999",
                "Backend dev", "Bengaluru", 3.0, "alice-gh", "linkedin.com/in/alice", List.of(1L)
        );
        Skill javaSkill = new Skill("Java", "Backend");
        javaSkill.setSkillId(1L);

        when(developerRepository.findByEmailOrPhoneNumber("alice@example.com", "9999999999"))
                .thenReturn(Optional.empty());
        when(developerRepository.findByLinkedInURL("linkedin.com/in/alice"))
                .thenReturn(Optional.empty());
        when(developerRepository.findByGithubInURL("alice-gh"))
                .thenReturn(Optional.empty());
        when(skillRepository.findAllById(any())).thenReturn(List.of(javaSkill));
        when(developerRepository.save(any(Developer.class))).thenAnswer(invocation -> {
            Developer saved = invocation.getArgument(0);
            saved.setDeveloperId(10L);
            return saved;
        });

        DeveloperResponseDTO response = developerService.addDeveloper(request);
        assertNotNull(response);
        assertEquals(10L, response.getId());
        assertEquals("Alice", response.getName());
        assertEquals(List.of("Java"), response.getSkills());
    }

    @Test
    void addDeveloper_returnsNullOnDuplicateEmailOrPhone() {
        CreateDeveloperRequestDTO request = new CreateDeveloperRequestDTO();
        request.setEmail("dup@example.com");
        request.setPhoneNumber("1234567890");

        when(developerRepository.findByEmailOrPhoneNumber("dup@example.com", "1234567890"))
                .thenReturn(Optional.of(new Developer()));

        assertNull(developerService.addDeveloper(request));
    }

    @Test
    void patchDeveloper_preservesUntouchedFields() {
        Developer existing = new Developer(1L, "Bob", "bob@example.com", "8888888888");
        existing.setBio("Original bio");
        existing.setCity("Pune");
        existing.setYearsOfExperience(4.0);

        PatchDeveloperRequestDTO patch = new PatchDeveloperRequestDTO();
        patch.setBio("Updated bio");

        when(developerRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(developerRepository.save(any(Developer.class))).thenAnswer(inv -> inv.getArgument(0));

        DeveloperResponseDTO response = developerService.updateDeveloper(1L, patch);
        assertNotNull(response);
        assertEquals("Bob", response.getName());
        assertEquals("bob@example.com", response.getEmail());
        assertEquals("Pune", response.getCity());
        assertEquals("Updated bio", response.getBio());
    }

    @Test
    void replaceDeveloper_returnsNullWhenNotFound() {
        when(developerRepository.findById(99L)).thenReturn(Optional.empty());
        assertNull(developerService.replaceDeveloper(99L, new UpdateDeveloperRequestDTO()));
    }
}
