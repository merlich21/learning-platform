package com.example.learningplatform.service;

import com.example.learningplatform.dto.Requests.ReviewInput;
import com.example.learningplatform.dto.Views;
import com.example.learningplatform.dto.Views.ReviewView;
import com.example.learningplatform.entity.*;
import com.example.learningplatform.enums.*;
import com.example.learningplatform.exception.PlatformException;
import com.example.learningplatform.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReviewService {
    private final CourseReviewRepository reviews;
    private final CourseRepository courses;
    private final UserRepository users;
    private final EnrollmentRepository enrollments;

    public ReviewService(CourseReviewRepository reviews, CourseRepository courses, UserRepository users, EnrollmentRepository enrollments) {
        this.reviews = reviews;
        this.courses = courses;
        this.users = users;
        this.enrollments = enrollments;
    }

    @Transactional
    public ReviewView create(Long courseId, ReviewInput input) {
        Course course = Checks.get(courses, courseId, "Course");
        User student = Checks.get(users, input.studentId(), "Student");
        Checks.role(student, UserRole.STUDENT);
        Enrollment enrollment = enrollments.findByUserIdAndCourseId(student.getId(), courseId)
                .orElseThrow(() -> PlatformException.forbidden("Student is not enrolled"));
        if (enrollment.getStatus() != EnrollmentStatus.COMPLETED)
            throw PlatformException.forbidden("Complete the course first");
        if (reviews.existsByStudentIdAndCourseId(student.getId(), courseId))
            throw PlatformException.conflict("Review already exists");
        if (input.rating() == null || input.rating() < 1 || input.rating() > 5)
            throw PlatformException.invalid("Rating must be 1–5");
        CourseReview review = new CourseReview();
        review.setCourse(course);
        review.setStudent(student);
        review.setRating(input.rating());
        review.setComment(Checks.optional(input.comment(), "comment", 10000));
        review.setCreatedAt(LocalDateTime.now());
        return Views.review(reviews.save(review));
    }

    public List<ReviewView> byCourse(Long courseId) {
        Checks.get(courses, courseId, "Course");
        return reviews.findByCourseId(courseId).stream().map(Views::review).toList();
    }
}
