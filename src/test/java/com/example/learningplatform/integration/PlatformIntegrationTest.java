package com.example.learningplatform.integration;

import com.example.learningplatform.dto.Requests.*;
import com.example.learningplatform.dto.Views.*;
import com.example.learningplatform.entity.*;
import com.example.learningplatform.entity.Module;
import com.example.learningplatform.enums.*;
import com.example.learningplatform.exception.PlatformException;
import com.example.learningplatform.repository.*;
import com.example.learningplatform.service.*;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.hibernate.Hibernate;
import org.hibernate.LazyInitializationException;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PlatformIntegrationTest {
    private static final EmbeddedPostgres POSTGRES = startPostgres();

    private static EmbeddedPostgres startPostgres() {
        try {
            return EmbeddedPostgres.builder().setServerConfig("unix_socket_directories", "").start();
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    @DynamicPropertySource
    static void db(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> POSTGRES.getJdbcUrl("postgres", "postgres"));
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> "");
    }

    @AfterAll
    static void stopDatabase() throws IOException {
        POSTGRES.close();
    }

    @Autowired
    UserService users;
    @Autowired
    CatalogService catalog;
    @Autowired
    EnrollmentService enrollments;
    @Autowired
    AssignmentService assignments;
    @Autowired
    QuizService quizzes;
    @Autowired
    ReviewService reviews;
    @Autowired
    UserRepository userRepo;
    @Autowired
    CourseRepository courseRepo;
    @Autowired
    CategoryRepository categoryRepo;
    @Autowired
    ModuleRepository moduleRepo;
    @Autowired
    LessonRepository lessonRepo;
    @Autowired
    TagRepository tagRepo;
    @Autowired
    EnrollmentRepository enrollmentRepo;
    @Autowired
    SubmissionRepository submissionRepo;
    @Autowired
    QuizSubmissionRepository resultRepo;
    @Autowired
    PlatformTransactionManager txManager;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    MockMvc mvc;

    record Fixture(UserView teacher, UserView student, CourseView course, ModuleView module, LessonView lesson) {
    }

    private Fixture fixture() {
        String key = UUID.randomUUID().toString();
        var teacher = users.register(new UserInput("Teacher", "t-" + key + "@example.test", UserRole.TEACHER));
        var student = users.register(new UserInput("Student", "s-" + key + "@example.test", UserRole.STUDENT));
        var category = catalog.createCategory("Category " + key);
        var course = catalog.createCourse(new CourseInput("Hibernate", "ORM", category.id(), teacher.id(), 20, null));
        var module = catalog.addModule(course.id(), teacher.id(), new ModuleInput("Module 1", 1, "Introduction"));
        var lesson = catalog.addLesson(module.id(), teacher.id(), new LessonInput("Lesson", "Content", null));
        return new Fixture(teacher, student, course, module, lesson);
    }

    @Test
    void schemaContainsAllSixteenTablesAndForeignKeys() {
        var tables = jdbc.queryForList("select table_name from information_schema.tables where table_schema='public' and table_type='BASE TABLE'", String.class);
        assertThat(tables).containsExactlyInAnyOrder("users", "profiles", "courses", "categories", "enrollments", "modules", "lessons",
                "assignments", "submissions", "quizzes", "questions", "answer_options", "quiz_submissions", "course_reviews", "tags", "course_tag");
        var fk = jdbc.queryForObject("select count(*) from information_schema.table_constraints where table_schema='public' and constraint_type='FOREIGN KEY'", Long.class);
        assertThat(fk).isEqualTo(19L);
        assertThat(jdbc.queryForObject("select version()", String.class)).contains("PostgreSQL");
    }

    @Test
    void userProfileCrudAndUniqueEmail() {
        var f = fixture();
        var profile = users.saveProfile(f.student.id(), new ProfileInput("Bio", null));
        assertThat(users.getProfile(f.student.id()).id()).isEqualTo(profile.id());
        var updated = users.update(f.student.id(), new UserInput("Updated", f.student.email(), UserRole.STUDENT));
        assertThat(users.get(updated.id()).name()).isEqualTo("Updated");
        assertThatThrownBy(() -> users.register(new UserInput("Duplicate", f.student.email().toUpperCase(Locale.ROOT), UserRole.STUDENT)))
                .isInstanceOf(PlatformException.class);
        users.delete(f.student.id());
        assertThat(userRepo.existsById(f.student.id())).isFalse();
        assertThat(jdbc.queryForObject("select count(*) from profiles where id=?", Long.class, profile.id())).isZero();
    }

    @Test
    void cascadePersistReadUpdateAndDeleteWithoutDeletingTag() {
        var f = fixture();
        var tx = new TransactionTemplate(txManager);
        Long newCourseId = tx.execute(status -> {
            Course course = new Course();
            course.setTitle("Cascade");
            course.setDescription("Old");
            course.setTeacher(userRepo.getReferenceById(f.teacher.id()));
            course.setCategory(categoryRepo.getReferenceById(f.course.categoryId()));
            Module module = new Module();
            module.setTitle("Cascade module");
            module.setOrderIndex(1);
            Lesson lesson = new Lesson();
            lesson.setTitle("Cascade lesson");
            lesson.setContent("Text");
            module.addLesson(lesson);
            course.addModule(module);
            return courseRepo.saveAndFlush(course).getId();
        });
        var detail = catalog.get(newCourseId);
        assertThat(detail.modules()).hasSize(1);
        assertThat(detail.modules().get(0).lessons()).hasSize(1);
        Long moduleId = detail.modules().get(0).id(), lessonId = detail.modules().get(0).lessons().get(0).id();
        catalog.updateCourse(newCourseId, f.teacher.id(), new CourseInput("Changed", "New", f.course.categoryId(), f.teacher.id(), 30, null));
        assertThat(catalog.get(newCourseId).course().description()).isEqualTo("New");
        var tag = catalog.createTag("Tag " + UUID.randomUUID());
        catalog.attachTag(newCourseId, f.teacher.id(), tag.id());
        assertThat(catalog.get(newCourseId).course().tags()).containsExactly(tag);
        catalog.deleteCourse(newCourseId, f.teacher.id());
        assertThat(courseRepo.existsById(newCourseId)).isFalse();
        assertThat(moduleRepo.existsById(moduleId)).isFalse();
        assertThat(lessonRepo.existsById(lessonId)).isFalse();
        assertThat(tagRepo.existsById(tag.id())).isTrue();
    }

    @Test
    void enrollmentPreventsDuplicatesAndProtectedDeletion() {
        var f = fixture();
        var e = enrollments.enrollStudent(f.course.id(), f.student.id());
        assertThat(enrollmentRepo.findById(e.id())).isPresent();
        assertThat(enrollments.byCourse(f.course.id())).containsExactly(e);
        assertThat(enrollments.byStudent(f.student.id())).containsExactly(e);
        assertThatThrownBy(() -> enrollments.enrollStudent(f.course.id(), f.student.id())).isInstanceOf(PlatformException.class);
        assertThatThrownBy(() -> enrollments.enrollStudent(f.course.id(), f.teacher.id())).isInstanceOf(PlatformException.class);
        assertThatThrownBy(() -> catalog.deleteCourse(f.course.id(), f.teacher.id())).isInstanceOf(PlatformException.class);
        enrollments.unenroll(f.course.id(), f.student.id());
        assertThat(enrollmentRepo.existsById(e.id())).isFalse();
        catalog.deleteCourse(f.course.id(), f.teacher.id());
    }

    @Test
    void assignmentSubmissionGradingAndResultsArePersisted() {
        var f = fixture();
        var a = assignments.createAssignment(f.lesson.id(), f.teacher.id(), new AssignmentInput("Task", "Write entity", LocalDateTime.now().plusDays(1), 100));
        assertThatThrownBy(() -> assignments.submitAssignment(f.student.id(), a.id(), "Solution")).isInstanceOf(PlatformException.class);
        enrollments.enrollStudent(f.course.id(), f.student.id());
        var s = assignments.submitAssignment(f.student.id(), a.id(), "Solution");
        assertThat(s.status()).isEqualTo(SubmissionStatus.SUBMITTED);
        assertThat(s.score()).isNull();
        assertThatThrownBy(() -> assignments.submitAssignment(f.student.id(), a.id(), "Again")).isInstanceOf(PlatformException.class);
        assertThatThrownBy(() -> assignments.grade(s.id(), f.teacher.id(), new GradeInput(101, "", false))).isInstanceOf(PlatformException.class);
        assignments.grade(s.id(), f.teacher.id(), new GradeInput(90, "Great", true));
        var stored = submissionRepo.findById(s.id()).orElseThrow();
        assertThat(stored.getScore()).isEqualTo(90);
        assertThat(stored.getStatus()).isEqualTo(SubmissionStatus.ACCEPTED);
        assertThat(assignments.byAssignment(a.id(), f.teacher.id())).hasSize(1);
        assertThat(assignments.byStudent(f.student.id()).get(0).feedback()).isEqualTo("Great");
        enrollments.unenroll(f.course.id(), f.student.id());
        assertThatThrownBy(() -> catalog.deleteCourse(f.course.id(), f.teacher.id())).isInstanceOf(PlatformException.class);
    }

    @Test
    void quizSingleMultipleChoiceAndResult() {
        var f = fixture();
        enrollments.enrollStudent(f.course.id(), f.student.id());
        var quiz = quizzes.createQuiz(f.module.id(), f.teacher.id(), new QuizInput("Test", 10, List.of(
                new QuestionInput("Single", QuestionType.SINGLE_CHOICE, List.of(new OptionInput("Yes", true), new OptionInput("No", false))),
                new QuestionInput("Multiple", QuestionType.MULTIPLE_CHOICE, List.of(new OptionInput("A", true), new OptionInput("B", true), new OptionInput("C", false))))));
        var q1 = quiz.questions().get(0);
        var q2 = quiz.questions().get(1);
        var correct = Map.of(q1.id(), Set.of(q1.options().get(0).id()), q2.id(), Set.of(q2.options().get(0).id(), q2.options().get(1).id()));
        var result = quizzes.takeQuiz(f.student.id(), quiz.id(), correct);
        assertThat(result.score()).isEqualTo(2);
        assertThat(quizzes.byStudent(f.student.id())).hasSize(1);
        assertThat(quizzes.byQuiz(quiz.id(), f.teacher.id())).hasSize(1);
        assertThat(quizzes.byCourse(f.course.id(), f.teacher.id())).hasSize(1);
        assertThat(resultRepo.findById(result.id()).orElseThrow().getScore()).isEqualTo(2);
        assertThat(quizzes.takeQuiz(f.student.id(), quiz.id(), Map.of(q2.id(), Set.of(q2.options().get(0).id()))).score()).isZero();
        assertThatThrownBy(() -> quizzes.takeQuiz(f.student.id(), quiz.id(), Map.of(q1.id(), Set.of(q2.options().get(0).id()))))
                .isInstanceOf(PlatformException.class);
        enrollments.unenroll(f.course.id(), f.student.id());
        assertThatThrownBy(() -> catalog.deleteCourse(f.course.id(), f.teacher.id())).isInstanceOf(PlatformException.class);
    }

    @Test
    void lazyInitializationExceptionAndThreeSolutions() {
        var f = fixture();
        var detached = courseRepo.findById(f.course.id()).orElseThrow();
        assertThat(Hibernate.isInitialized(detached.getModules())).isFalse();
        assertThatThrownBy(() -> detached.getModules().size()).isInstanceOf(LazyInitializationException.class);
        assertThat(courseRepo.findWithModules(f.course.id()).orElseThrow().getModules()).hasSize(1);
        assertThat(courseRepo.findGraphById(f.course.id()).orElseThrow().getModules()).hasSize(1);
        assertThat(catalog.get(f.course.id()).modules().get(0).lessons()).hasSize(1);
    }

    @Test
    void completedCourseReview() {
        var f = fixture();
        enrollments.enrollStudent(f.course.id(), f.student.id());
        assertThatThrownBy(() -> reviews.create(f.course.id(), new ReviewInput(f.student.id(), 5, "Good"))).isInstanceOf(PlatformException.class);
        enrollments.complete(f.course.id(), f.student.id(), f.teacher.id());
        var review = reviews.create(f.course.id(), new ReviewInput(f.student.id(), 5, "Good"));
        assertThat(reviews.byCourse(f.course.id())).extracting(ReviewView::id).containsExactly(review.id());
    }

    @Test
    void restWorksWithoutOpenSessionInViewAndReturnsErrors() throws Exception {
        var f = fixture();
        mvc.perform(get("/api/courses/" + f.course.id())).andExpect(status().isOk())
                .andExpect(jsonPath("$.modules[0].lessons[0].title").value("Lesson"));
        mvc.perform(get("/api/courses/999999999")).andExpect(status().isNotFound());
        mvc.perform(post("/api/courses/" + f.course.id() + "/enroll").param("user", f.student.id().toString())).andExpect(status().isCreated());
        mvc.perform(post("/api/courses/" + f.course.id() + "/enroll").param("user", f.student.id().toString())).andExpect(status().isConflict());
        mvc.perform(post("/api/users").contentType("application/json").content("{\"name\":\"Bad\",\"email\":\"bad\",\"role\":\"STUDENT\"}"))
                .andExpect(status().isBadRequest());
    }
}
