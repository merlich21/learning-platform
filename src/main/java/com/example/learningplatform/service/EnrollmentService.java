package com.example.learningplatform.service;

import com.example.learningplatform.dto.Views;
import com.example.learningplatform.dto.Views.EnrollmentView;
import com.example.learningplatform.entity.*;
import com.example.learningplatform.enums.*;
import com.example.learningplatform.exception.PlatformException;
import com.example.learningplatform.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class EnrollmentService {
    private static final Logger log = LoggerFactory.getLogger(EnrollmentService.class);
    private final EnrollmentRepository enrollments;
    private final CourseRepository courses;
    private final UserRepository users;

    public EnrollmentService(EnrollmentRepository enrollments, CourseRepository courses, UserRepository users) {
        this.enrollments = enrollments;
        this.courses = courses;
        this.users = users;
    }

    @Transactional
    public EnrollmentView enrollStudent(Long courseId, Long studentId) {
        Course course = Checks.get(courses, courseId, "Course");
        User student = Checks.get(users, studentId, "Student");
        Checks.role(student, UserRole.STUDENT);
        if (enrollments.existsByUserIdAndCourseId(studentId, courseId))
            throw PlatformException.conflict("Student is already enrolled");
        Enrollment e = new Enrollment();
        e.setCourse(course);
        e.setUser(student);
        e.setEnrollDate(LocalDate.now());
        e.setStatus(EnrollmentStatus.ACTIVE);
        enrollments.save(e);
        log.info("Student {} enrolled in course {}", studentId, courseId);
        return Views.enrollment(e);
    }

    @Transactional
    public void unenroll(Long courseId, Long studentId) {
        Enrollment e = find(courseId, studentId);
        enrollments.delete(e);
        log.info("Student {} unenrolled from {}", studentId, courseId);
    }

    @Transactional
    public EnrollmentView complete(Long courseId, Long studentId, Long teacherId) {
        Enrollment e = find(courseId, studentId);
        Checks.owner(e.getCourse(), teacherId);
        e.setStatus(EnrollmentStatus.COMPLETED);
        return Views.enrollment(e);
    }

    public List<EnrollmentView> byCourse(Long courseId) {
        Checks.get(courses, courseId, "Course");
        return enrollments.findByCourseId(courseId).stream().map(Views::enrollment).toList();
    }

    public List<EnrollmentView> byStudent(Long studentId) {
        Checks.role(Checks.get(users, studentId, "Student"), UserRole.STUDENT);
        return enrollments.findByUserId(studentId).stream().map(Views::enrollment).toList();
    }

    private Enrollment find(Long courseId, Long studentId) {
        Checks.get(courses, courseId, "Course");
        Checks.role(Checks.get(users, studentId, "Student"), UserRole.STUDENT);
        return enrollments.findByUserIdAndCourseId(studentId, courseId).orElseThrow(() -> PlatformException.missing("Enrollment not found"));
    }

    void requireActive(Long courseId, Long studentId) {
        Enrollment e = enrollments.findByUserIdAndCourseId(studentId, courseId)
                .orElseThrow(() -> PlatformException.forbidden("Student is not enrolled in course"));
        if (e.getStatus() != EnrollmentStatus.ACTIVE) throw PlatformException.forbidden("Enrollment is not active");
    }
}
