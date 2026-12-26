# Отчёт о тестировании Learning Platform

Дата проверки: 26.12.2026.

## Среда

- Linux x86_64
- Java 17.0.18 LTS
- Maven 3.9.11
- Spring Boot 3.5.8; Hibernate 6.6.36.Final
- PostgreSQL 17.7, отдельная временная БД Embedded PostgreSQL
- JUnit 5 / Spring Boot Test / MockMvc

Команда: `mvn clean verify`. Приложение компилируется с параметром release 17.

## Результаты автоматических интеграционных тестов

| Тест | Проверка | Результат |
|---|---|---|
| schemaContainsAllSixteenTablesAndForeignKeys | Схема: 16 таблиц, 19 FK, реальная PostgreSQL | PASS |
| userProfileCrudAndUniqueEmail | User / Profile: создание, чтение, изменение, удаление, уникальность email, каскад профиля | PASS |
| cascadePersistReadUpdateAndDeleteWithoutDeletingTag | Каскадное сохранение Course–Module–Lesson, чтение / обновление, ManyToMany, удаление контента без удаления тега | PASS |
| enrollmentPreventsDuplicatesAndProtectedDeletion | Запись, чтение списков, запрет дублей и неподходящей роли, защищённое удаление, отписка | PASS |
| assignmentSubmissionGradingAndResultsArePersisted | Сдача, активная запись, повторная сдача, проверка диапазона оценки, сохранение оценки и комментария | PASS |
| quizSingleMultipleChoiceAndResult | SINGLE_CHOICE, MULTIPLE_CHOICE, частичный ответ, чужой вариант, сохранение и выборка результатов | PASS |
| lazyInitializationExceptionAndThreeSolutions | Исключение вне сессии; JOIN FETCH, EntityGraph, транзакционный DTO | PASS |
| completedCourseReview | Отзыв только после завершения курса | PASS |
| restWorksWithoutOpenSessionInViewAndReturnsErrors | Вложенный JSON, коды 200, 201, 400, 404, 409 | PASS |

Фрагмент фактического консольного вывода:

```text
[INFO] Compiling 51 source files with javac [debug parameters release 17] to target/classes
[INFO] Tests run: 9, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 20.33 s -- in com.example.learningplatform.integration.PlatformIntegrationTest
[INFO] Tests run: 9, Failures: 0, Errors: 0, Skipped: 0
[INFO] --- spring-boot:3.5.8:repackage (repackage) @ learning-platform ---
[INFO] BUILD SUCCESS
```

## Проверка собранного приложения

Исполняемый JAR дополнительно запущен с профилем demo на отдельной новой базе PostgreSQL 17.7. Успешно созданы демонстрационные данные (3 пользователя, курс, 2 модуля, уроки, задание, тест). Проверены реальные HTTP-запросы, а не только MockMvc. Фактический вывод smoke-проверки:

```text
GET / 200
GET /app.js 200
GET /api/users 200
GET /api/courses 200
GET /api/courses/1 200
POST /api/courses/1/enroll?user=2 201
POST /api/assignments/1/submit 201
PUT /api/submissions/1/grade?teacherId=1 200
GET /api/quizzes/1 200
POST /api/quizzes/1/take 201
GET /api/users/2/assignments 200
GET /api/users/2/quiz-results 200
DEMO SMOKE TEST PASSED
```

Автоматически проверены присвоенная оценка 95 баллов и 2 правильных ответа. JavaScript дополнительно проверен командой node --check.

## Вывод

Все девять автоматических тестов и дополнительная HTTP smoke-проверка прошли успешно. Для повторной проверки в целевой среде используйте команды из README.
