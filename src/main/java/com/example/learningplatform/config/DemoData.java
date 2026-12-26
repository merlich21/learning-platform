package com.example.learningplatform.config;

import com.example.learningplatform.dto.Requests.*;
import com.example.learningplatform.enums.*;
import com.example.learningplatform.repository.UserRepository;
import com.example.learningplatform.service.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Component
@Profile("demo")
public class DemoData implements CommandLineRunner {
    private final UserRepository repo;
    private final UserService users;
    private final CatalogService catalog;
    private final AssignmentService assignments;
    private final QuizService quizzes;

    public DemoData(UserRepository repo, UserService users, CatalogService catalog, AssignmentService assignments, QuizService quizzes) {
        this.repo = repo;
        this.users = users;
        this.catalog = catalog;
        this.assignments = assignments;
        this.quizzes = quizzes;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (repo.existsByEmailIgnoreCase("teacher@example.test")) return;
        var teacher = users.register(new UserInput("Анна Петрова", "teacher@example.test", UserRole.TEACHER));
        users.register(new UserInput("Иван Смирнов", "student@example.test", UserRole.STUDENT));
        users.register(new UserInput("Мария Волкова", "student2@example.test", UserRole.STUDENT));
        users.saveProfile(teacher.id(), new ProfileInput("Преподаватель Java и баз данных", null));
        var category = catalog.createCategory("Программирование");
        var tag = catalog.createTag("Hibernate");
        var course = catalog.createCourse(new CourseInput("Основы Hibernate", "ORM, JPA, связи и транзакции", category.id(), teacher.id(), 24, LocalDate.now()));
        catalog.attachTag(course.id(), teacher.id(), tag.id());
        var m1 = catalog.addModule(course.id(), teacher.id(), new ModuleInput("Введение в ORM", 1, "Сущности и репозитории"));
        var l1 = catalog.addLesson(m1.id(), teacher.id(), new LessonInput("Что такое JPA?", "JPA описывает стандарт отображения объектов Java на таблицы реляционной БД. Hibernate реализует этот стандарт.", null));
        catalog.addLesson(m1.id(), teacher.id(), new LessonInput("Репозитории", "JpaRepository предоставляет операции CRUD.", null));
        assignments.createAssignment(l1.id(), teacher.id(), new AssignmentInput("Первая сущность", "Опишите класс JPA с первичным ключом.", null, 100));
        quizzes.createQuiz(m1.id(), teacher.id(), new QuizInput("Проверка знаний", 10, List.of(
                new QuestionInput("Какая аннотация обозначает JPA-сущность?", QuestionType.SINGLE_CHOICE,
                        List.of(new OptionInput("@Entity", true), new OptionInput("@Service", false))),
                new QuestionInput("Какие аннотации описывают отношения?", QuestionType.MULTIPLE_CHOICE,
                        List.of(new OptionInput("@OneToMany", true), new OptionInput("@ManyToOne", true), new OptionInput("@Value", false))))));
        var m2 = catalog.addModule(course.id(), teacher.id(), new ModuleInput("Связи и транзакции", 2, "Lazy Loading"));
        catalog.addLesson(m2.id(), teacher.id(), new LessonInput("Ленивая загрузка", "Коллекции загружаются по требованию внутри открытой сессии.", null));
    }
}
