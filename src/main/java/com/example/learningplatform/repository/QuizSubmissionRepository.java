package com.example.learningplatform.repository;

import com.example.learningplatform.entity.QuizSubmission;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.*;

public interface QuizSubmissionRepository extends JpaRepository<QuizSubmission, Long> {
    List<QuizSubmission> findByStudentId(Long studentId);

    List<QuizSubmission> findByQuizId(Long quizId);

    List<QuizSubmission> findByQuizModuleCourseId(Long courseId);

    boolean existsByQuizModuleCourseId(Long courseId);

    boolean existsByQuizId(Long quizId);
}
