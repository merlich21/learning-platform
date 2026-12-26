package com.example.learningplatform.controller;

import com.example.learningplatform.dto.Requests.*;
import com.example.learningplatform.dto.Views.*;
import com.example.learningplatform.service.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService users;
    private final EnrollmentService enrollments;
    private final AssignmentService assignments;
    private final QuizService quizzes;

    public UserController(UserService users, EnrollmentService enrollments, AssignmentService assignments, QuizService quizzes) {
        this.users = users;
        this.enrollments = enrollments;
        this.assignments = assignments;
        this.quizzes = quizzes;
    }

    @GetMapping
    public List<UserView> list() {
        return users.list();
    }

    @GetMapping("/{id}")
    public UserView get(@PathVariable Long id) {
        return users.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserView register(@RequestBody UserInput input) {
        return users.register(input);
    }

    @PutMapping("/{id}")
    public UserView update(@PathVariable Long id, @RequestBody UserInput input) {
        return users.update(id, input);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        users.delete(id);
    }

    @GetMapping("/{id}/profile")
    public ProfileView getProfile(@PathVariable Long id) {
        return users.getProfile(id);
    }

    @PutMapping("/{id}/profile")
    public ProfileView saveProfile(@PathVariable Long id, @RequestBody ProfileInput input) {
        return users.saveProfile(id, input);
    }

    @GetMapping("/{id}/courses")
    public List<EnrollmentView> courses(@PathVariable Long id) {
        return enrollments.byStudent(id);
    }

    @GetMapping("/{id}/assignments")
    public List<SubmissionView> submissions(@PathVariable Long id) {
        return assignments.byStudent(id);
    }

    @GetMapping("/{id}/quiz-results")
    public List<QuizResultView> results(@PathVariable Long id) {
        return quizzes.byStudent(id);
    }
}
