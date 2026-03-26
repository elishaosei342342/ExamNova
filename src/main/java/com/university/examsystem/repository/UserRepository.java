package com.university.examsystem.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.university.examsystem.model.User;

/**
 * Data access for Users.
 * findByEmail() is the most critical method —
 * used by Spring Security during every login.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Used by Spring Security login
    Optional<User> findByEmail(String email);

    // Check if email already registered
    boolean existsByEmail(String email);

    // Find all users by role name
    @Query("SELECT u FROM User u JOIN u.roles r WHERE r.name = :roleName")
    List<User> findAllByRoleName(
        @org.springframework.data.repository.query.Param("roleName")
        com.university.examsystem.enums.RoleType roleName
    );

    // Search users by name or email
    @Query("SELECT u FROM User u WHERE " +
           "LOWER(u.firstName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(u.lastName)  LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(u.email)     LIKE LOWER(CONCAT('%', :query, '%'))")
    List<User> searchUsers(
        @org.springframework.data.repository.query.Param("query")
        String query
    );
}