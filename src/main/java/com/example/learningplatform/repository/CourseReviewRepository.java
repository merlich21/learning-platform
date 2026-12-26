package com.example.learningplatform.repository;

import com.example.learningplatform.entity.CourseReview;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.*;

public interface CourseReviewRepository extends JpaRepository<CourseReview, Long> {
    boolean existsByCourseId(Long courseId);

    boolean existsByStudentIdAndCourseId(Long studentId, Long courseId);

    List<CourseReview> findByCourseId(Long courseId);
}
