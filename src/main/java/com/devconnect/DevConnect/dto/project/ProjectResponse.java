package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.Project;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

public class ProjectResponse {

    private Long projectId;
    private String projectTitle;
    private String projectDescription;
    private String gitHubUrl;
    private Long projectOwnerId;
    private String projectOwnerName;
    private List<String> techStack;
    private List<Long> memberIds;
    private LocalDateTime projectCreatedAt;

    public ProjectResponse() {
    }

    public static ProjectResponse from(Project project) {
        ProjectResponse response = new ProjectResponse();
        response.projectId = project.getProjectId();
        response.projectTitle = project.getProjectTitle();
        response.projectDescription = project.getProjectDescription();
        response.gitHubUrl = project.getGitHubUrl();

        if (project.getProjectOwner() != null) {
            response.projectOwnerId = project.getProjectOwner().getId();
            response.projectOwnerName = project.getProjectOwner().getName();
        }

        if (project.getTechStack() != null) {
            response.techStack = project.getTechStack()
                    .stream()
                    .map(skill -> skill.getName())
                    .sorted()
                    .collect(Collectors.toList());
        } else {
            response.techStack = List.of();
        }

        if (project.getMembers() != null) {
            response.memberIds = project.getMembers()
                    .stream()
                    .map(member -> member.getDeveloper().getId())
                    .distinct()
                    .sorted()
                    .collect(Collectors.toList());
        } else {
            response.memberIds = List.of();
        }

        response.projectCreatedAt = project.getProjectCreatedAt();
        return response;
    }

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public String getProjectTitle() {
        return projectTitle;
    }

    public void setProjectTitle(String projectTitle) {
        this.projectTitle = projectTitle;
    }

    public String getProjectDescription() {
        return projectDescription;
    }

    public void setProjectDescription(String projectDescription) {
        this.projectDescription = projectDescription;
    }

    public String getGitHubUrl() {
        return gitHubUrl;
    }

    public void setGitHubUrl(String gitHubUrl) {
        this.gitHubUrl = gitHubUrl;
    }

    public Long getProjectOwnerId() {
        return projectOwnerId;
    }

    public void setProjectOwnerId(Long projectOwnerId) {
        this.projectOwnerId = projectOwnerId;
    }

    public String getProjectOwnerName() {
        return projectOwnerName;
    }

    public void setProjectOwnerName(String projectOwnerName) {
        this.projectOwnerName = projectOwnerName;
    }

    public List<String> getTechStack() {
        return techStack;
    }

    public void setTechStack(List<String> techStack) {
        this.techStack = techStack;
    }

    public List<Long> getMemberIds() {
        return memberIds;
    }

    public void setMemberIds(List<Long> memberIds) {
        this.memberIds = memberIds;
    }

    public LocalDateTime getProjectCreatedAt() {
        return projectCreatedAt;
    }

    public void setProjectCreatedAt(LocalDateTime projectCreatedAt) {
        this.projectCreatedAt = projectCreatedAt;
    }
}
