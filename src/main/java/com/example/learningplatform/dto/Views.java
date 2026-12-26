package com.example.learningplatform.dto;

import com.example.learningplatform.entity.*;
import com.example.learningplatform.entity.Module;
import com.example.learningplatform.enums.*;

import java.time.*;
import java.util.*;

/**
 * Only scalar values and immutable collections cross the transaction boundary.
 */
public final class Views {
    private Views() {
    }

    public record UserView(Long id, String name, String email, UserRole role) {
    }

    public record ProfileView(Long id, Long userId, String bio, String avatarUrl) {
    }

    public record NamedView(Long id, String name) {
    }

    public record CourseView(Long id, String title, String description, Long categoryId, String category,
                             Long teacherId, String teacher, Integer duration, LocalDate startDate,
                             List<NamedView> tags) {
    }

    public record CourseDetails(CourseView course, List<ModuleView> modules) {
    }

    public record ModuleView(Long id, Long courseId, String title, int orderIndex, String description,
                             List<LessonView> lessons, Long quizId) {
    }

    public record LessonView(Long id, Long moduleId, String title, String content, String videoUrl,
                             List<AssignmentView> assignments) {
    }

    public record AssignmentView(Long id, Long lessonId, String title, String description, LocalDateTime dueDate,
                                 int maxScore) {
    }

    public record EnrollmentView(Long id, Long userId, String student, Long courseId, String course,
                                 LocalDate enrollDate, EnrollmentStatus status) {
    }

    public record SubmissionView(Long id, Long assignmentId, Long studentId, String student, String content,
                                 LocalDateTime submittedAt, Integer score, String feedback, SubmissionStatus status) {
    }

    public record OptionView(Long id, String text) {
    }

    public record QuestionView(Long id, String text, QuestionType type, List<OptionView> options) {
    }

    public record QuizView(Long id, Long moduleId, String title, Integer timeLimit, List<QuestionView> questions) {
    }

    public record QuizResultView(Long id, Long quizId, Long studentId, String student, int score,
                                 LocalDateTime takenAt) {
    }

    public record ReviewView(Long id, Long courseId, Long studentId, String student, int rating, String comment,
                             LocalDateTime createdAt) {
    }

    public static UserView user(User u) {
        return new UserView(u.getId(), u.getName(), u.getEmail(), u.getRole());
    }

    public static ProfileView profile(Profile p) {
        return new ProfileView(p.getId(), p.getUser().getId(), p.getBio(), p.getAvatarUrl());
    }

    public static NamedView category(Category c) {
        return new NamedView(c.getId(), c.getName());
    }

    public static NamedView tag(Tag t) {
        return new NamedView(t.getId(), t.getName());
    }

    public static CourseView course(Course c) {
        return new CourseView(c.getId(), c.getTitle(), c.getDescription(), c.getCategory().getId(),
                c.getCategory().getName(), c.getTeacher().getId(), c.getTeacher().getName(),
                c.getDuration(), c.getStartDate(), c.getTags().stream().map(Views::tag).toList());
    }

    public static CourseDetails details(Course c) {
        return new CourseDetails(course(c), c.getModules().stream().map(Views::module).toList());
    }

    public static ModuleView module(Module m) {
        return new ModuleView(m.getId(), m.getCourse().getId(), m.getTitle(), m.getOrderIndex(), m.getDescription(),
                m.getLessons().stream().map(Views::lesson).toList(), m.getQuiz() == null ? null : m.getQuiz().getId());
    }

    public static LessonView lesson(Lesson l) {
        return new LessonView(l.getId(), l.getModule().getId(), l.getTitle(), l.getContent(), l.getVideoUrl(),
                l.getAssignments().stream().map(Views::assignment).toList());
    }

    public static AssignmentView assignment(Assignment a) {
        return new AssignmentView(a.getId(), a.getLesson().getId(), a.getTitle(), a.getDescription(), a.getDueDate(), a.getMaxScore());
    }

    public static EnrollmentView enrollment(Enrollment e) {
        return new EnrollmentView(e.getId(), e.getUser().getId(), e.getUser().getName(), e.getCourse().getId(),
                e.getCourse().getTitle(), e.getEnrollDate(), e.getStatus());
    }

    public static SubmissionView submission(Submission s) {
        return new SubmissionView(s.getId(), s.getAssignment().getId(), s.getStudent().getId(), s.getStudent().getName(),
                s.getContent(), s.getSubmittedAt(), s.getScore(), s.getFeedback(), s.getStatus());
    }

    public static QuizView quiz(Quiz q) {
        return new QuizView(q.getId(), q.getModule().getId(), q.getTitle(), q.getTimeLimit(), q.getQuestions().stream()
                .map(question -> new QuestionView(question.getId(), question.getText(), question.getType(),
                        question.getOptions().stream().map(o -> new OptionView(o.getId(), o.getText())).toList())).toList());
    }

    public static QuizResultView result(QuizSubmission s) {
        return new QuizResultView(s.getId(), s.getQuiz().getId(), s.getStudent().getId(), s.getStudent().getName(), s.getScore(), s.getTakenAt());
    }

    public static ReviewView review(CourseReview r) {
        return new ReviewView(r.getId(), r.getCourse().getId(), r.getStudent().getId(), r.getStudent().getName(),
                r.getRating(), r.getComment(), r.getCreatedAt());
    }
}
