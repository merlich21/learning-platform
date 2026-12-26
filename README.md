# Learning Platform

Учебная платформа на Java 17: управление курсами, модулями, уроками, записями студентов, домашними заданиями и тестированием. Реализовано по ТЗ на Spring Boot + Hibernate/JPA + PostgreSQL.

## 1. Стек и требования

- JDK 17, Maven 3.9+, PostgreSQL 17.
- Spring Boot 3.5.8, Spring Data JPA, Hibernate (версии управляются Spring Boot).
- Spring MVC, JSON, HTML/CSS/JavaScript (опциональный этап 5).
- JUnit 5, Spring Boot Test, MockMvc, Embedded PostgreSQL 17.7 — реальная PostgreSQL, не H2.

## 2. Запуск

### Создание базы

В установленной PostgreSQL откройте psql под административной учётной записью (например, на Linux: `sudo -u postgres psql`; в Windows — SQL Shell / psql). Выполните в новой локальной БД:

```sql
CREATE ROLE postgres WITH LOGIN PASSWORD 'your_local_password';
CREATE DATABASE learning_platform OWNER postgres;
```

Используйте свой пароль вместо примера. Если роль и база уже созданы, повторно их создавать не нужно.

### Переменные подключения

В корне проекта (там, где находится `pom.xml`):

Linux/macOS (Bash):

```bash
export DB_URL=jdbc:postgresql://localhost:5432/learning_platform
export DB_USERNAME=postgres
export DB_PASSWORD='your_local_password'
mvn clean verify
mvn spring-boot:run -Dspring-boot.run.profiles=demo
```

Windows (PowerShell):

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/learning_platform"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "your_local_password"
mvn clean verify
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```

Или после сборки запустите исполняемый JAR:

```bash
java -jar target/learning-platform-1.0.0.jar --spring.profiles.active=demo
```

Откройте **http://localhost:8080**. Порт можно поменять переменной `SERVER_PORT`.

### Параметры приложения

`src/main/resources/application.properties` содержит параметры подключения через переменные среды. Хранимые пароли отсутствуют в исходниках. По умолчанию Hibernate использует `ddl-auto=update`: при запуске приложение автоматически создаёт/обновляет схему в указанной БД. Не используйте `create` или `create-drop` для базы с ценными данными. Профиль `demo` добавляет демонстрационные данные при первом запуске (в чистой базе); без профиля база будет пустой. При старте с профилем создаются преподаватель Анна Петрова, два студента, категория, тег, курс «Основы Hibernate», два модуля, уроки, домашнее задание и тест.

## 3. Демонстрационный сценарий

1. На странице выберите Ивана Смирнова (STUDENT) и курс «Основы Hibernate».
2. Нажмите «Записаться». В разделе «Мои результаты» появится запись.
3. Откройте первый урок, отправьте текст решения домашнего задания.
4. Откройте тест, выберите ответы и завершите тест. Балл равен числу полностью правильно отвеченных вопросов.
5. Переключитесь на Анну Петрову (TEACHER), откройте «Проверить решения», выставьте балл и комментарий.
6. Снова выберите студента: отображается сохранённая оценка, комментарий и результаты теста.
7. Преподаватель может просмотреть записанных студентов, завершить обучение, добавить модуль, урок или задание. Создание тестов и дополнительные операции доступны через REST API.

Полный список эндпойнтов, форматы JSON и примеры: [docs/API.md](docs/API.md).

## 4. Структура проекта и архитектура

```text
learning-platform/
├── pom.xml
├── README.md
├── docs/
│   ├── DESIGN.md              # модель, архитектура, этапы ТЗ
│   ├── API.md                 # эндпойнты и примеры JSON
│   └── TEST_REPORT.md         # фактические результаты проверок
├── src/main/java/com/example/learningplatform/
│   ├── LearningPlatformApplication.java
│   ├── entity/                # 15 JPA-сущностей + MappedSuperclass
│   ├── enums/                 # роли, статусы, типы вопросов
│   ├── repository/            # 15 интерфейсов JpaRepository
│   ├── service/               # бизнес-логика и транзакции
│   ├── dto/                   # запросы и безопасные представления
│   ├── exception/             # бизнес-исключения
│   ├── controller/            # REST и обработка ошибок
│   └── config/                # генерация demo-данных
├── src/main/resources/
│   ├── application.properties
│   └── static/                # веб-интерфейс
└── src/test/
    ├── java/.../integration/PlatformIntegrationTest.java
    └── resources/application-test.properties
```

Архитектура приложения (слоистая, монолит):

![img.png](img.png)

Контроллер → сервис → репозиторий → Hibernate → PostgreSQL. DTO формируются **внутри** транзакций. Контроллеры не сериализуют JPA-объекты, поэтому двунаправленные связи и ленивая загрузка не приводят к циклическим JSON-ссылкам или ошибкам вне сессии.


## 5. Модель данных

Ровно 15 классов с `@Entity`: User, Profile, Course, Category, Enrollment, Module, Lesson, Assignment, Submission, Quiz, Question, AnswerOption, QuizSubmission, CourseReview, Tag. `BaseEntity` — это `@MappedSuperclass`, не отдельная сущность. Таблица `course_tag` реализует ManyToMany и не имеет собственного класса: всего 16 таблиц.

- OneToOne: User–Profile, Module–Quiz.
- OneToMany / ManyToOne: Course–Module, Module–Lesson, Lesson–Assignment, Assignment–Submission, Quiz–Question, Question–AnswerOption и другие.
- ManyToMany: Course–Tag; User–Course через Enrollment.

Все коллекции явно помечены FetchType.LAZY. В PostgreSQL настроены внешние ключи, NOT NULL, уникальный email и пары student/assignment, user/course и другие ограничения.

Подробная ER-диаграмма:

![img_1.png](img_1.png)

## 6. Тестирование

```bash
mvn clean verify
```

Интеграционные тесты автоматически запускают временный экземпляр настоящей PostgreSQL 17.7 на свободном порту (Embedded PostgreSQL). Для них не требуется установленный PostgreSQL или Docker; запускать Maven нужно от обычного пользователя, не root. База приложения и тестовая БД полностью разделены. Поддерживаемый и проверенный вариант запуска тестов — Linux x86_64, в Windows при проблемах с бинарниками используйте WSL2. При первом запуске Maven загружает зависимости из Maven Central.

Тесты запускают контекст Spring, проверяют 16 таблиц, внешние ключи, CRUD, связи, каскадирование, запреты удаления, повторную запись, оценки, вычисление баллов, REST-коды, отзывы и Lazy Loading.

Отчёт Surefire: `target/surefire-reports/`. Фактический протокол предоставлен в [docs/TEST_REPORT.md](docs/TEST_REPORT.md).

### Lazy Loading

```java
// После выхода из репозитория транзакция уже завершена:
Course course = courseRepository.findById(id).orElseThrow();
course.getModules().size(); // LazyInitializationException
```

Три корректных способа:
- `CatalogService.get(id)` и построение DTO в read-only-транзакции.
- `CourseRepository.findWithModules(id)` — JPQL JOIN FETCH.
- `CourseRepository.findGraphById(id)` — EntityGraph.

`spring.jpa.open-in-view=false`. Для обратной стороны OneToOne Hibernate может выполнять дополнительные запросы: JPA LAZY для to-one является подсказкой, гарантии нулевых запросов нет.

## 7. Проектные решения и границы

- Удаление курса без учебных результатов каскадно удаляет контент; при наличии записей, решений, пройденных тестов или отзывов удаление запрещено. Теги, преподаватели и категории сохраняются.
- Студент должен быть активно записан на курс для сдачи задания/прохождения теста. Одна работа на задание, оценка в допустимых пределах, дедлайн проверяется.
- Тест может содержать SINGLE_CHOICE и MULTIPLE_CHOICE, повторные попытки разрешены, ответы точно сравниваются с набором верных вариантов. Храним суммарный результат, не выбранные варианты. timeLimit — информационное поле в минутах, обязательный таймер заданием не требуется.
- Отзыв — после перевода Enrollment в COMPLETED, один отзыв на студента и курс.
- Длительность курса — в часах. Даты/время домашних работ — LocalDateTime на сервере.
- ID пользователя/преподавателя передаётся явно. Проверяются бизнес-роли и владение курсом, но аутентификация не реализована (Spring Security является опциональным расширением).
- Схема генерируется Hibernate; миграции Flyway/Liquibase не требуются. Интерфейс предназначен для учебной демонстрации, REST покрывает расширенные действия.
- Для одновременных повторных записей/решений действуют уникальные ограничения БД; при конфликте возвращается HTTP 409.


