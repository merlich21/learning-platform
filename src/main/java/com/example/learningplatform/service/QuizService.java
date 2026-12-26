package com.example.learningplatform.service;

import com.example.learningplatform.dto.Requests.*;
import com.example.learningplatform.dto.Views;
import com.example.learningplatform.dto.Views.*;
import com.example.learningplatform.entity.*;
import com.example.learningplatform.entity.Module;
import com.example.learningplatform.enums.*;
import com.example.learningplatform.exception.PlatformException;
import com.example.learningplatform.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class QuizService {
    private static final Logger log = LoggerFactory.getLogger(QuizService.class);
    private final QuizRepository quizzes;
    private final ModuleRepository modules;
    private final UserRepository users;
    private final CourseRepository courses;
    private final QuizSubmissionRepository results;
    private final EnrollmentService enrollmentService;

    public QuizService(QuizRepository quizzes, ModuleRepository modules, UserRepository users,
                       QuizSubmissionRepository results, EnrollmentService enrollmentService, CourseRepository courses) {
        this.quizzes = quizzes;
        this.modules = modules;
        this.users = users;
        this.results = results;
        this.enrollmentService = enrollmentService;
        this.courses = courses;
    }

    @Transactional
    public QuizView createQuiz(Long moduleId, Long teacherId, QuizInput input) {
        Module module = Checks.get(modules, moduleId, "Module");
        Checks.owner(module.getCourse(), teacherId);
        if (quizzes.findByModuleId(moduleId).isPresent()) throw PlatformException.conflict("Module already has a quiz");
        Quiz quiz = new Quiz();
        quiz.setModule(module);
        quiz.setTitle(Checks.text(input.title(), "title", 200));
        if (input.timeLimit() != null) Checks.positive(input.timeLimit(), "timeLimit");
        quiz.setTimeLimit(input.timeLimit());
        if (input.questions() == null || input.questions().isEmpty())
            throw PlatformException.invalid("Quiz needs questions");
        for (QuestionInput q : input.questions()) quiz.addQuestion(buildQuestion(q));
        module.setQuiz(quiz);
        quizzes.saveAndFlush(quiz);
        log.info("Created quiz {}", quiz.getId());
        return Views.quiz(quiz);
    }

    private Question buildQuestion(QuestionInput input) {
        if (input == null || input.type() == null) throw PlatformException.invalid("Question type is required");
        if (input.options() == null || input.options().size() < 2)
            throw PlatformException.invalid("At least two options required");
        Question question = new Question();
        question.setText(Checks.text(input.text(), "question", 10000));
        question.setType(input.type());
        int correct = 0;
        for (OptionInput option : input.options()) {
            if (option == null || option.correct() == null)
                throw PlatformException.invalid("Option and correctness are required");
            AnswerOption a = new AnswerOption();
            a.setText(Checks.text(option.text(), "option", 10000));
            a.setCorrect(option.correct());
            question.addOption(a);
            if (a.isCorrect()) correct++;
        }
        if (correct == 0 || (question.getType() == QuestionType.SINGLE_CHOICE && correct != 1))
            throw PlatformException.invalid("Invalid number of correct options");
        return question;
    }

    public QuizView get(Long id) {
        return Views.quiz(Checks.get(quizzes, id, "Quiz"));
    }

    @Transactional
    public void deleteQuiz(Long quizId, Long teacherId) {
        Quiz q = Checks.get(quizzes, quizId, "Quiz");
        Checks.owner(q.getModule().getCourse(), teacherId);
        if (results.existsByQuizId(quizId)) throw PlatformException.conflict("Quiz has results");
        q.getModule().setQuiz(null);
        quizzes.delete(q);
        quizzes.flush();
    }

    @Transactional
    public QuizResultView takeQuiz(Long studentId, Long quizId, Map<Long, Set<Long>> answers) {
        Quiz quiz = Checks.get(quizzes, quizId, "Quiz");
        User student = Checks.get(users, studentId, "Student");
        Checks.role(student, UserRole.STUDENT);
        enrollmentService.requireActive(quiz.getModule().getCourse().getId(), studentId);
        if (answers == null) throw PlatformException.invalid("answers are required");
        if (quiz.getQuestions().isEmpty()) throw PlatformException.invalid("Quiz has no questions");
        Set<Long> questionIds = quiz.getQuestions().stream().map(Question::getId).collect(Collectors.toSet());
        if (!questionIds.containsAll(answers.keySet())) throw PlatformException.invalid("Unknown question");
        int correct = 0;
        for (Question question : quiz.getQuestions()) {
            Set<Long> selected = answers.getOrDefault(question.getId(), Set.of());
            if (selected == null) throw PlatformException.invalid("Answer cannot be null");
            Set<Long> available = question.getOptions().stream().map(AnswerOption::getId).collect(Collectors.toSet());
            if (!available.containsAll(selected)) throw PlatformException.invalid("Option does not belong to question");
            if (question.getType() == QuestionType.SINGLE_CHOICE && selected.size() > 1)
                throw PlatformException.invalid("Single choice accepts at most one option");
            Set<Long> expected = question.getOptions().stream().filter(AnswerOption::isCorrect)
                    .map(AnswerOption::getId).collect(Collectors.toSet());
            if (!expected.isEmpty() && selected.equals(expected)) correct++;
        }
        QuizSubmission result = new QuizSubmission();
        result.setQuiz(quiz);
        result.setStudent(student);
        result.setScore(correct);
        result.setTakenAt(LocalDateTime.now());
        results.save(result);
        log.info("Saved quiz result {}: {} correct", result.getId(), correct);
        return Views.result(result);
    }

    public List<QuizResultView> byStudent(Long studentId) {
        Checks.role(Checks.get(users, studentId, "Student"), UserRole.STUDENT);
        return results.findByStudentId(studentId).stream().map(Views::result).toList();
    }

    public List<QuizResultView> byQuiz(Long quizId, Long teacherId) {
        Quiz q = Checks.get(quizzes, quizId, "Quiz");
        Checks.owner(q.getModule().getCourse(), teacherId);
        return results.findByQuizId(quizId).stream().map(Views::result).toList();
    }

    public List<QuizResultView> byCourse(Long courseId, Long teacherId) {
        Checks.owner(Checks.get(courses, courseId, "Course"), teacherId);
        return results.findByQuizModuleCourseId(courseId).stream().map(Views::result).toList();
    }
}
