package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillRepository skillRepository;

    public DeveloperServiceImpl(DeveloperRepository developerRepository, SkillRepository skillRepository) {
        this.developerRepository = developerRepository;
        this.skillRepository = skillRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerRepository.findAll()
                .stream()
                .map(DeveloperResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public DeveloperResponseDTO getDeveloperByID(Long developerId) {
        return developerRepository.findById(developerId)
                .map(DeveloperResponseDTO::from)
                .orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill) {
        return developerRepository.findDevelopersBySkill(skill)
                .stream()
                .map(DeveloperResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DeveloperResponseDTO addDeveloper(CreateDeveloperRequestDTO requestDTO) {
        if (hasDuplicateForCreate(requestDTO)) {
            return null;
        }

        Developer newDeveloper = new Developer();
        newDeveloper.setName(requestDTO.getName());
        newDeveloper.setEmail(requestDTO.getEmail());
        newDeveloper.setPhoneNumber(requestDTO.getPhoneNumber());
        newDeveloper.setBio(requestDTO.getBio());
        newDeveloper.setCity(requestDTO.getCity());
        newDeveloper.setYearsOfExperience(requestDTO.getYearsOfExperience());
        newDeveloper.setGithubInURL(requestDTO.getGitHubUrl());
        newDeveloper.setLinkedInURL(requestDTO.getLinkedInUrl());
        newDeveloper.setSkills(resolveSkills(requestDTO.getSkillIds()));

        Developer savedDeveloper = developerRepository.save(newDeveloper);
        return DeveloperResponseDTO.from(savedDeveloper);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO requestDTO) {
        Developer existing = developerRepository.findById(developerId).orElse(null);
        if (existing == null) {
            return null;
        }

        checkDuplicateForUpdate(
                developerId,
                requestDTO.getEmail(),
                requestDTO.getPhoneNumber(),
                requestDTO.getLinkedInUrl(),
                requestDTO.getGitHubUrl()
        );

        existing.setName(requestDTO.getName());
        existing.setEmail(requestDTO.getEmail());
        existing.setPhoneNumber(requestDTO.getPhoneNumber());
        existing.setBio(requestDTO.getBio());
        existing.setCity(requestDTO.getCity());
        existing.setYearsOfExperience(requestDTO.getYearsOfExperience());
        existing.setGithubInURL(requestDTO.getGitHubUrl());
        existing.setLinkedInURL(requestDTO.getLinkedInUrl());
        existing.setSkills(resolveSkills(requestDTO.getSkillIds()));

        Developer savedDeveloper = developerRepository.save(existing);
        return DeveloperResponseDTO.from(savedDeveloper);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long developerId, PatchDeveloperRequestDTO requestDTO) {
        Developer existing = developerRepository.findById(developerId).orElse(null);
        if (existing == null) {
            return null;
        }

        checkDuplicateForUpdate(
                developerId,
                requestDTO.getEmail(),
                requestDTO.getPhoneNumber(),
                requestDTO.getLinkedInUrl(),
                requestDTO.getGitHubUrl()
        );

        if (requestDTO.getName() != null) {
            existing.setName(requestDTO.getName());
        }
        if (requestDTO.getEmail() != null) {
            existing.setEmail(requestDTO.getEmail());
        }
        if (requestDTO.getPhoneNumber() != null) {
            existing.setPhoneNumber(requestDTO.getPhoneNumber());
        }
        if (requestDTO.getBio() != null) {
            existing.setBio(requestDTO.getBio());
        }
        if (requestDTO.getCity() != null) {
            existing.setCity(requestDTO.getCity());
        }
        if (requestDTO.getYearsOfExperience() != null) {
            existing.setYearsOfExperience(requestDTO.getYearsOfExperience());
        }
        if (requestDTO.getGitHubUrl() != null) {
            existing.setGithubInURL(requestDTO.getGitHubUrl());
        }
        if (requestDTO.getLinkedInUrl() != null) {
            existing.setLinkedInURL(requestDTO.getLinkedInUrl());
        }
        if (requestDTO.getSkillIds() != null) {
            existing.setSkills(resolveSkills(requestDTO.getSkillIds()));
        }

        Developer savedDeveloper = developerRepository.save(existing);
        return DeveloperResponseDTO.from(savedDeveloper);
    }

    private boolean hasDuplicateForCreate(CreateDeveloperRequestDTO requestDTO) {
        if (developerRepository.findByEmailOrPhoneNumber(requestDTO.getEmail(), requestDTO.getPhoneNumber()).isPresent()) {
            return true;
        }
        if (requestDTO.getLinkedInUrl() != null
                && developerRepository.findByLinkedInURL(requestDTO.getLinkedInUrl()).isPresent()) {
            return true;
        }
        return requestDTO.getGitHubUrl() != null
                && developerRepository.findByGithubInURL(requestDTO.getGitHubUrl()).isPresent();
    }

    private void checkDuplicateForUpdate(
            Long developerId,
            String email,
            String phoneNumber,
            String linkedInUrl,
            String githubUrl) {
        if (email != null && isOwnedByAnother(developerRepository.findByEmail(email), developerId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already in use");
        }
        if (phoneNumber != null && isOwnedByAnother(developerRepository.findByPhoneNumber(phoneNumber), developerId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Phone number already in use");
        }
        if (linkedInUrl != null && isOwnedByAnother(developerRepository.findByLinkedInURL(linkedInUrl), developerId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "LinkedIn URL already in use");
        }
        if (githubUrl != null && isOwnedByAnother(developerRepository.findByGithubInURL(githubUrl), developerId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "GitHub URL already in use");
        }
    }

    private boolean isOwnedByAnother(Optional<Developer> found, Long currentDeveloperId) {
        return found.isPresent() && !found.get().getDeveloperId().equals(currentDeveloperId);
    }

    private List<Skill> resolveSkills(List<Long> skillIds) {
        if (skillIds == null || skillIds.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> distinctIds = new HashSet<>(skillIds);
        List<Skill> skills = skillRepository.findAllById(distinctIds);
        if (skills.size() != distinctIds.size()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "One or more skill IDs were not found");
        }
        return skills;
    }
}
