package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequest;
import com.devconnect.DevConnect.dto.project.PatchProjectRequest;
import com.devconnect.DevConnect.dto.project.ProjectResponse;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequest;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final SkillRepository skillRepository;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository,
            SkillRepository skillRepository) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.skillRepository = skillRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getAllProjects() {
        return projectRepository.findAll()
                .stream()
                .map(ProjectResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponse getProjectById(Long projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found with id: " + projectId));

        return ProjectResponse.from(project);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjectBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return List.of();
        }
        return projectRepository.findProjectsBySkill(skill.trim())
                .stream()
                .map(ProjectResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjectByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Developer not found with id: " + developerId);
        }

        return projectRepository.findProjectsByDeveloperId(developerId)
                .stream()
                .map(ProjectResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public ProjectResponse createProject(CreateProjectRequest request) {
        requireNonBlank(request.getProjectTitle(), "Project title is required");
        requireNonBlank(request.getProjectDescription(), "Project description is required");
        if (request.getProjectOwnerId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Project owner ID is required");
        }

        Developer owner = developerRepository.findById(request.getProjectOwnerId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Owner developer not found with id: " + request.getProjectOwnerId()));

        String title = request.getProjectTitle().trim();
        String gitHubUrl = normalizeOptional(request.getGitHubUrl());

        if (projectRepository.existsByProjectTitleIgnoreCaseAndProjectOwner_Id(title, owner.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A project with this title already exists for the specified owner"
            );
        }
        if (gitHubUrl != null && projectRepository.existsByGitHubUrlIgnoreCase(gitHubUrl)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A project with this GitHub URL already exists"
            );
        }

        Project project = new Project();
        project.setProjectTitle(title);
        project.setProjectDescription(request.getProjectDescription().trim());
        project.setProjectOwner(owner);
        project.setGitHubUrl(gitHubUrl);
        project.setTechStack(resolveSkills(request.getTechStack()));
        syncMembers(project, owner, request.getMemberIds());

        Project saved = projectRepository.save(project);
        return ProjectResponse.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponse replaceProject(Long projectId, UpdateProjectRequest request) {
        Project existing = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found with id: " + projectId));

        requireNonBlank(request.getProjectTitle(), "Project title is required");
        requireNonBlank(request.getProjectDescription(), "Project description is required");
        if (request.getProjectOwnerId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Project owner ID is required");
        }

        Developer owner = developerRepository.findById(request.getProjectOwnerId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Owner developer not found with id: " + request.getProjectOwnerId()));

        String title = request.getProjectTitle().trim();
        String gitHubUrl = normalizeOptional(request.getGitHubUrl());

        if (projectRepository.existsByProjectTitleIgnoreCaseAndProjectOwner_IdAndProjectIdNot(
                title, owner.getId(), projectId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another project with this title already exists for the specified owner"
            );
        }
        if (gitHubUrl != null && projectRepository.existsByGitHubUrlIgnoreCaseAndProjectIdNot(gitHubUrl, projectId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another project with this GitHub URL already exists"
            );
        }

        existing.setProjectTitle(title);
        existing.setProjectDescription(request.getProjectDescription().trim());
        existing.setProjectOwner(owner);
        existing.setGitHubUrl(gitHubUrl);
        existing.setTechStack(resolveSkills(request.getTechStack()));
        syncMembers(existing, owner, request.getMemberIds());

        Project updated = projectRepository.saveAndFlush(existing);
        return ProjectResponse.from(updated);
    }

    @Override
    @Transactional
    public ProjectResponse updateProject(Long projectId, PatchProjectRequest request) {
        Project existing = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found with id: " + projectId));

        Developer targetOwner = existing.getProjectOwner();
        if (request.getProjectOwnerId() != null) {
            targetOwner = developerRepository.findById(request.getProjectOwnerId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Owner developer not found with id: " + request.getProjectOwnerId()));
        }

        String targetTitle = existing.getProjectTitle();
        if (request.getProjectTitle() != null) {
            requireNonBlank(request.getProjectTitle(), "Project title must not be blank");
            targetTitle = request.getProjectTitle().trim();
        }

        if (request.getProjectTitle() != null || request.getProjectOwnerId() != null) {
            if (projectRepository.existsByProjectTitleIgnoreCaseAndProjectOwner_IdAndProjectIdNot(
                    targetTitle, targetOwner.getId(), projectId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Another project with this title already exists for the specified owner"
                );
            }
            existing.setProjectTitle(targetTitle);
            existing.setProjectOwner(targetOwner);
        }

        if (request.getProjectDescription() != null) {
            requireNonBlank(request.getProjectDescription(), "Project description must not be blank");
            existing.setProjectDescription(request.getProjectDescription().trim());
        }

        if (request.getGitHubUrl() != null) {
            String gitHubUrl = normalizeOptional(request.getGitHubUrl());
            if (gitHubUrl != null && projectRepository.existsByGitHubUrlIgnoreCaseAndProjectIdNot(gitHubUrl, projectId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Another project with this GitHub URL already exists"
                );
            }
            existing.setGitHubUrl(gitHubUrl);
        }

        if (request.getTechStack() != null) {
            existing.setTechStack(resolveSkills(request.getTechStack()));
        }

        if (request.getMemberIds() != null) {
            syncMembers(existing, targetOwner, request.getMemberIds());
        }

        Project updated = projectRepository.saveAndFlush(existing);
        return ProjectResponse.from(updated);
    }

    private void syncMembers(Project project, Developer owner, List<Long> memberIds) {
        Set<Long> desiredIds = new LinkedHashSet<>();
        if (memberIds != null) {
            for (Long memberId : memberIds) {
                if (memberId != null) {
                    desiredIds.add(memberId);
                }
            }
        }

        project.getMembers().removeIf(member -> !desiredIds.contains(member.getDeveloper().getId()));

        Set<Long> existingMemberIds = new HashSet<>();
        for (ProjectMember member : project.getMembers()) {
            existingMemberIds.add(member.getDeveloper().getId());
        }

        for (Long memberId : desiredIds) {
            if (!existingMemberIds.contains(memberId)) {
                Developer memberDev = developerRepository.findById(memberId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND, "Member developer not found with id: " + memberId));
                ProjectMemberRole role = memberId.equals(owner.getId())
                        ? ProjectMemberRole.ADMIN
                        : ProjectMemberRole.MEMBER;
                project.getMembers().add(new ProjectMember(memberDev, project, role));
            }
        }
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
