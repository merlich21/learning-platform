package com.example.learningplatform.controller;

import com.example.learningplatform.dto.Requests.*;
import com.example.learningplatform.dto.Views.*;
import com.example.learningplatform.service.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/courses")
public class CourseController {
    private final CatalogService catalog;
    private final EnrollmentService enrollments;
    private final ReviewService reviews;
    private final QuizService quizzes;

    public CourseController(CatalogService catalog, EnrollmentService enrollments, ReviewService reviews, QuizService quizzes) {
        this.catalog = catalog;
        this.enrollments = enrollments;
        this.reviews = reviews;
        this.quizzes = quizzes;
    }

    @GetMapping
    public List<CourseView> list(@RequestParam(required = false) Long categoryId) {
        return catalog.list(categoryId);
    }

    @GetMapping("/{id}")
    public CourseDetails get(@PathVariable Long id) {
        return catalog.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CourseView create(@RequestBody CourseInput input) {
        return catalog.createCourse(input);
    }

    @PutMapping("/{id}")
    public CourseView update(@PathVariable Long id, @RequestParam Long teacherId, @RequestBody CourseInput input) {
        return catalog.updateCourse(id, teacherId, input);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @RequestParam Long teacherId) {
        catalog.deleteCourse(id, teacherId);
    }

    @PostMapping("/{id}/modules")
    @ResponseStatus(HttpStatus.CREATED)
    public ModuleView addModule(@PathVariable Long id, @RequestParam Long teacherId, @RequestBody ModuleInput input) {
        return catalog.addModule(id, teacherId, input);
    }

    @PutMapping("/{id}/tags/{tagId}")
    public CourseView attachTag(@PathVariable Long id, @PathVariable Long tagId, @RequestParam Long teacherId) {
        return catalog.attachTag(id, teacherId, tagId);
    }

    @DeleteMapping("/{id}/tags/{tagId}")
    public CourseView detachTag(@PathVariable Long id, @PathVariable Long tagId, @RequestParam Long teacherId) {
        return catalog.detachTag(id, teacherId, tagId);
    }

    @PostMapping("/{id}/enroll")
    @ResponseStatus(HttpStatus.CREATED)
    public EnrollmentView enroll(@PathVariable Long id, @RequestParam Long user) {
        return enrollments.enrollStudent(id, user);
    }

    @DeleteMapping("/{id}/enroll")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unenroll(@PathVariable Long id, @RequestParam Long user) {
        enrollments.unenroll(id, user);
    }

    @PutMapping("/{id}/complete")
    public EnrollmentView complete(@PathVariable Long id, @RequestParam Long user, @RequestParam Long teacherId) {
        return enrollments.complete(id, user, teacherId);
    }

    @GetMapping("/{id}/students")
    public List<EnrollmentView> students(@PathVariable Long id) {
        return enrollments.byCourse(id);
    }

    @GetMapping("/{id}/reviews")
    public List<ReviewView> reviews(@PathVariable Long id) {
        return reviews.byCourse(id);
    }

    @PostMapping("/{id}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewView review(@PathVariable Long id, @RequestBody ReviewInput input) {
        return reviews.create(id, input);
    }

    @GetMapping("/{id}/quiz-results")
    public List<QuizResultView> results(@PathVariable Long id, @RequestParam Long teacherId) {
        return quizzes.byCourse(id, teacherId);
    }
}
