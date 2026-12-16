package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {

    /**
     * Find all projects where the developer is either the project owner
     * or an enrolled member, avoiding duplicates.
     */
    @Query("SELECT DISTINCT p FROM Project p LEFT JOIN p.members m " +
            "WHERE p.owner.developerId = :developerId OR m.developer.developerId = :developerId")
    List<Project> findProjectsByDeveloperId(@Param("developerId") Long developerId);

    /**
     * Find all distinct projects associated with a given skill name (case-insensitive)
     * through either the project owner's skills or any project member's skills.
     */
    @Query("SELECT DISTINCT p FROM Project p " +
            "LEFT JOIN p.owner o LEFT JOIN o.skills os " +
            "LEFT JOIN p.members m LEFT JOIN m.developer md LEFT JOIN md.skills ms " +
            "WHERE LOWER(os.name) = LOWER(:skillName) OR LOWER(ms.name) = LOWER(:skillName)")
    List<Project> findProjectsBySkill(@Param("skillName") String skillName);
}
