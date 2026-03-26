package com.university.examsystem.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.university.examsystem.enums.RoleType;
import com.university.examsystem.model.Role;

/**
 * Data access for Roles.
 * Used during user registration to assign roles.
 */
@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {

    // Find role by its enum type e.g. ROLE_STUDENT
    Optional<Role> findByName(RoleType name);
}