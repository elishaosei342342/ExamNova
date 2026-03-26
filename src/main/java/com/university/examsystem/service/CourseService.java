package com.university.examsystem.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.university.examsystem.exception.ResourceNotFoundException;
import com.university.examsystem.exception.UnauthorizedException;
import com.university.examsystem.model.Course;
import com.university.examsystem.model.Enrollment;
import com.university.examsystem.model.User;
import com.university.examsystem.repository.CourseRepository;
import com.university.examsystem.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Manages courses and student enrollments.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CourseService {

    private final CourseRepository courseRepository;
    private final UserRepository userRepository;

    public List<Course> getAllCourses() {
        return courseRepository.findByActiveTrue();
    }

    public Course getCourseById(Long id) {
        return courseRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Course", "id", id));
    }

    public List<Course> getCoursesByLecturer(Long lecturerId) {
        return courseRepository.findByLecturerId(lecturerId);
    }

    public List<Course> getCoursesByStudent(Long studentId) {
        return courseRepository.findCoursesByStudentId(studentId);
    }

    @Transactional
    public Course createCourse(Course course, Long lecturerId) {
        if (courseRepository.existsByCourseCode(course.getCourseCode())) {
            throw new IllegalArgumentException(
                "Course code already exists: " + course.getCourseCode());
        }
        User lecturer = userRepository.findById(lecturerId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Lecturer", "id", lecturerId));
        course.setLecturer(lecturer);
        log.info("Course created: {}", course.getCourseCode());
        return courseRepository.save(course);
    }

    @Transactional
    public Course updateCourse(Long id, Course updated, Long lecturerId) {
        Course course = getCourseById(id);
        if (!course.getLecturer().getId().equals(lecturerId)) {
            throw new UnauthorizedException(
                "You do not own this course");
        }
        course.setCourseName(updated.getCourseName());
        course.setDescription(updated.getDescription());
        return courseRepository.save(course);
    }

    @Transactional
    public void enrollStudent(Long courseId, Long studentId) {
        Course course = getCourseById(courseId);
        User student = userRepository.findById(studentId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Student", "id", studentId));

        Enrollment enrollment = Enrollment.builder()
            .course(course)
            .student(student)
            .build();

        course.getEnrollments().add(enrollment);
        courseRepository.save(course);
        log.info("Student {} enrolled in course {}", studentId, courseId);
    }

    @Transactional
    public void deleteCourse(Long id, Long lecturerId) {
        Course course = getCourseById(id);
        if (!course.getLecturer().getId().equals(lecturerId)) {
            throw new UnauthorizedException("You do not own this course");
        }
        course.setActive(false);
        courseRepository.save(course);
    }
}