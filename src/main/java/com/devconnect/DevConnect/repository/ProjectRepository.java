package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {

    boolean existsByProjectTitleIgnoreCaseAndProjectOwner_Id(String projectTitle, Long ownerId);

    boolean existsByProjectTitleIgnoreCaseAndProjectOwner_IdAndProjectIdNot(
            String projectTitle, Long ownerId, Long projectId);

    boolean existsByGitHubUrlIgnoreCase(String gitHubUrl);

    boolean existsByGitHubUrlIgnoreCaseAndProjectIdNot(String gitHubUrl, Long projectId);

    @Query("SELECT DISTINCT p FROM Project p JOIN p.techStack s WHERE LOWER(s.name) = LOWER(:skill)")
    List<Project> findProjectsBySkill(@Param("skill") String skill);

    @Query("SELECT DISTINCT p FROM Project p LEFT JOIN p.members m " +
            "WHERE p.projectOwner.id = :developerId OR m.developer.id = :developerId")
    List<Project> findProjectsByDeveloperId(@Param("developerId") Long developerId);
}
