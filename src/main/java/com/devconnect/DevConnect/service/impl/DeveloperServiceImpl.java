package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.DeveloperResponse;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequest;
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
import java.util.Set;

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
    public List<DeveloperResponse> getAllDevelopers() {
        return developerRepository.findAll()
                .stream()
                .map(DeveloperResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DeveloperResponse getDeveloperById(Long id) {
        Developer developer = developerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Developer not found with id: " + id));

        return DeveloperResponse.from(developer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponse> getDeveloperBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return List.of();
        }
        return developerRepository.getDeveloperBySkill(skill.trim())
                .stream()
                .map(DeveloperResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public DeveloperResponse createDeveloper(CreateDeveloperRequest request) {
        requireNonBlank(request.getName(), "Name is required");
        requireNonBlank(request.getEmail(), "Email is required");
        requireNonBlank(request.getPhoneNumber(), "Phone number is required");
        requireNonBlank(request.getBio(), "Bio is required");

        String email = request.getEmail().trim();
        String phoneNumber = request.getPhoneNumber().trim();

        if (developerRepository.existsByEmailOrPhoneNumber(email, phoneNumber)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Developer already exists with the provided email or phone number"
            );
        }

        Developer developer = new Developer();
        developer.setName(request.getName().trim());
        developer.setEmail(email);
        developer.setPhoneNumber(phoneNumber);
        developer.setBio(request.getBio().trim());
        developer.setCity(normalizeOptional(request.getCity()));
        developer.setYearsOfExperience(request.getYearsOfExperience());
        developer.setGithubInURL(normalizeOptional(request.getGithubUrl()));
        developer.setLinkedInURL(normalizeOptional(request.getLinkedInUrl()));
        developer.setSkills(resolveSkills(request.getSkills()));

        Developer saved = developerRepository.save(developer);
        return DeveloperResponse.from(saved);
    }

    @Override
    @Transactional
    public DeveloperResponse replaceDeveloper(Long id, UpdateDeveloperRequest request) {
        Developer existing = developerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Developer not found with id: " + id));

        requireNonBlank(request.getName(), "Name is required");
        requireNonBlank(request.getEmail(), "Email is required");
        requireNonBlank(request.getPhoneNumber(), "Phone number is required");
        requireNonBlank(request.getBio(), "Bio is required");

        String email = request.getEmail().trim();
        String phoneNumber = request.getPhoneNumber().trim();

        if (developerRepository.existsByEmailAndIdNot(email, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already in use by another developer");
        }
        if (developerRepository.existsByPhoneNumberAndIdNot(phoneNumber, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Phone number is already in use by another developer");
        }

        existing.setName(request.getName().trim());
        existing.setEmail(email);
        existing.setPhoneNumber(phoneNumber);
        existing.setBio(request.getBio().trim());
        existing.setCity(normalizeOptional(request.getCity()));
        existing.setYearsOfExperience(request.getYearsOfExperience());
        existing.setGithubInURL(normalizeOptional(request.getGithubUrl()));
        existing.setLinkedInURL(normalizeOptional(request.getLinkedInUrl()));
        existing.setSkills(resolveSkills(request.getSkills()));

        Developer updated = developerRepository.saveAndFlush(existing);
        return DeveloperResponse.from(updated);
    }

    @Override
    @Transactional
    public DeveloperResponse updateDeveloper(Long id, PatchDeveloperRequest request) {
        Developer existing = developerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Developer not found with id: " + id));

        if (request.getName() != null) {
            requireNonBlank(request.getName(), "Name must not be blank");
            existing.setName(request.getName().trim());
        }

        if (request.getEmail() != null) {
            requireNonBlank(request.getEmail(), "Email must not be blank");
            String email = request.getEmail().trim();
            if (developerRepository.existsByEmailAndIdNot(email, id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already in use by another developer");
            }
            existing.setEmail(email);
        }

        if (request.getPhoneNumber() != null) {
            requireNonBlank(request.getPhoneNumber(), "Phone number must not be blank");
            String phoneNumber = request.getPhoneNumber().trim();
            if (developerRepository.existsByPhoneNumberAndIdNot(phoneNumber, id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Phone number is already in use by another developer");
            }
            existing.setPhoneNumber(phoneNumber);
        }

        if (request.getBio() != null) {
            requireNonBlank(request.getBio(), "Bio must not be blank");
            existing.setBio(request.getBio().trim());
        }

        if (request.getCity() != null) {
            existing.setCity(normalizeOptional(request.getCity()));
        }

        if (request.getYearsOfExperience() != null) {
            existing.setYearsOfExperience(request.getYearsOfExperience());
        }

        if (request.getGithubUrl() != null) {
            existing.setGithubInURL(normalizeOptional(request.getGithubUrl()));
        }

        if (request.getLinkedInUrl() != null) {
            existing.setLinkedInURL(normalizeOptional(request.getLinkedInUrl()));
        }

        if (request.getSkills() != null) {
            existing.setSkills(resolveSkills(request.getSkills()));
        }

        Developer updated = developerRepository.saveAndFlush(existing);
        return DeveloperResponse.from(updated);
    }

    private List<Skill> resolveSkills(List<String> skillNames) {
        List<Skill> resolved = new ArrayList<>();
        if (skillNames == null) {
            return resolved;
        }
        Set<String> seen = new HashSet<>();
        for (String rawName : skillNames) {
            if (rawName == null || rawName.isBlank()) {
                continue;
            }
            String trimmed = rawName.trim();
            if (!seen.add(trimmed.toLowerCase())) {
                continue;
            }
            Skill skill = skillRepository.findFirstByNameIgnoreCase(trimmed)
                    .orElseGet(() -> skillRepository.save(new Skill(trimmed, "General")));
            resolved.add(skill);
        }
        return resolved;
    }

    private void requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
