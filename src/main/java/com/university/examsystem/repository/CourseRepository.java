package com.university.examsystem.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.university.examsystem.model.Course;

/**
 * Data access for Courses.
 */
@Repository
public interface CourseRepository extends JpaRepository<Course, Long> {

    // Find course by its unique code e.g. "CS301"
    Optional<Course> findByCourseCode(String courseCode);

    // Check if course code already exists
    boolean existsByCourseCode(String courseCode);

    // All courses owned by a specific lecturer
    List<Course> findByLecturerId(Long lecturerId);

    // All active courses
    List<Course> findByActiveTrue();

    // All courses a student is enrolled in
    @Query("SELECT c FROM Course c " +
           "JOIN c.enrollments e " +
           "WHERE e.student.id = :studentId " +
           "AND e.active = true")
    List<Course> findCoursesByStudentId(@Param("studentId") Long studentId);

    // Search by name or code
    @Query("SELECT c FROM Course c WHERE " +
           "LOWER(c.courseName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(c.courseCode) LIKE LOWER(CONCAT('%', :query, '%'))")
    List<Course> searchCourses(@Param("query") String query);
}