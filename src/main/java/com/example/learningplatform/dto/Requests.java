package com.example.learningplatform.dto;

import com.example.learningplatform.enums.*;
import java.time.*;
import java.util.*;

/** JSON payloads shared by the REST API and service layer. */
public final class Requests {
    private Requests() {}
    public record UserInput(String name, String email, UserRole role) {}
    public record ProfileInput(String bio, String avatarUrl) {}
    public record NameInput(String name) {}
    public record CourseInput(String title, String description, Long categoryId, Long teacherId, Integer duration, LocalDate startDate) {}
    public record ModuleInput(String title, Integer orderIndex, String description) {}
    public record LessonInput(String title, String content, String videoUrl) {}
    public record AssignmentInput(String title, String description, LocalDateTime dueDate, Integer maxScore) {}
    public record SubmissionInput(Long studentId, String content) {}
    public record GradeInput(Integer score, String feedback, Boolean accepted) {}
    public record OptionInput(String text, Boolean correct) {}
    public record QuestionInput(String text, QuestionType type, List<OptionInput> options) {}
    public record QuizInput(String title, Integer timeLimit, List<QuestionInput> questions) {}
    public record QuizAttempt(Long studentId, Map<Long, Set<Long>> answers) {}
    public record ReviewInput(Long studentId, Integer rating, String comment) {}
}
