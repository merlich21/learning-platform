package com.example.learningplatform.controller;

import com.example.learningplatform.dto.Requests.*;
import com.example.learningplatform.dto.Views.*;
import com.example.learningplatform.service.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ContentController {
    private final CatalogService catalog;
    private final AssignmentService assignments;
    private final QuizService quizzes;

    public ContentController(CatalogService catalog, AssignmentService assignments, QuizService quizzes) {
        this.catalog = catalog;
        this.assignments = assignments;
        this.quizzes = quizzes;
    }

    @GetMapping("/categories")
    public List<NamedView> categories() {
        return catalog.categories();
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public NamedView createCategory(@RequestBody NameInput input) {
        return catalog.createCategory(input.name());
    }

    @GetMapping("/tags")
    public List<NamedView> tags() {
        return catalog.tags();
    }

    @PostMapping("/tags")
    @ResponseStatus(HttpStatus.CREATED)
    public NamedView createTag(@RequestBody NameInput input) {
        return catalog.createTag(input.name());
    }

    @PutMapping("/modules/{id}")
    public ModuleView updateModule(@PathVariable Long id, @RequestParam Long teacherId, @RequestBody ModuleInput input) {
        return catalog.updateModule(id, teacherId, input);
    }

    @DeleteMapping("/modules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteModule(@PathVariable Long id, @RequestParam Long teacherId) {
        catalog.deleteModule(id, teacherId);
    }

    @PostMapping("/modules/{id}/lessons")
    @ResponseStatus(HttpStatus.CREATED)
    public LessonView addLesson(@PathVariable Long id, @RequestParam Long teacherId, @RequestBody LessonInput input) {
        return catalog.addLesson(id, teacherId, input);
    }

    @PutMapping("/lessons/{id}")
    public LessonView updateLesson(@PathVariable Long id, @RequestParam Long teacherId, @RequestBody LessonInput input) {
        return catalog.updateLesson(id, teacherId, input);
    }

    @DeleteMapping("/lessons/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLesson(@PathVariable Long id, @RequestParam Long teacherId) {
        catalog.deleteLesson(id, teacherId);
    }

    @PostMapping("/lessons/{id}/assignments")
    @ResponseStatus(HttpStatus.CREATED)
    public AssignmentView createAssignment(@PathVariable Long id, @RequestParam Long teacherId, @RequestBody AssignmentInput input) {
        return assignments.createAssignment(id, teacherId, input);
    }

    @GetMapping("/assignments/{id}")
    public AssignmentView assignment(@PathVariable Long id) {
        return assignments.get(id);
    }

    @PutMapping("/assignments/{id}")
    public AssignmentView updateAssignment(@PathVariable Long id, @RequestParam Long teacherId, @RequestBody AssignmentInput input) {
        return assignments.updateAssignment(id, teacherId, input);
    }

    @DeleteMapping("/assignments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAssignment(@PathVariable Long id, @RequestParam Long teacherId) {
        assignments.deleteAssignment(id, teacherId);
    }

    @PostMapping("/assignments/{id}/submit")
    @ResponseStatus(HttpStatus.CREATED)
    public SubmissionView submit(@PathVariable Long id, @RequestBody SubmissionInput input) {
        return assignments.submitAssignment(input.studentId(), id, input.content());
    }

    @GetMapping("/assignments/{id}/submissions")
    public List<SubmissionView> submissions(@PathVariable Long id, @RequestParam Long teacherId) {
        return assignments.byAssignment(id, teacherId);
    }

    @PutMapping("/submissions/{id}/grade")
    public SubmissionView grade(@PathVariable Long id, @RequestParam Long teacherId, @RequestBody GradeInput input) {
        return assignments.grade(id, teacherId, input);
    }

    @PostMapping("/modules/{id}/quiz")
    @ResponseStatus(HttpStatus.CREATED)
    public QuizView createQuiz(@PathVariable Long id, @RequestParam Long teacherId, @RequestBody QuizInput input) {
        return quizzes.createQuiz(id, teacherId, input);
    }

    @GetMapping("/quizzes/{id}")
    public QuizView quiz(@PathVariable Long id) {
        return quizzes.get(id);
    }

    @DeleteMapping("/quizzes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteQuiz(@PathVariable Long id, @RequestParam Long teacherId) {
        quizzes.deleteQuiz(id, teacherId);
    }

    @PostMapping("/quizzes/{id}/take")
    @ResponseStatus(HttpStatus.CREATED)
    public QuizResultView takeQuiz(@PathVariable Long id, @RequestBody QuizAttempt input) {
        return quizzes.takeQuiz(input.studentId(), id, input.answers());
    }

    @GetMapping("/quizzes/{id}/results")
    public List<QuizResultView> results(@PathVariable Long id, @RequestParam Long teacherId) {
        return quizzes.byQuiz(id, teacherId);
    }
}
