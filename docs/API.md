# REST API

Базовый URL: `http://localhost:8080/api`. Запросы с телом: `Content-Type: application/json`. ID из ответов необходимо подставлять в дальнейшие запросы. `teacherId` — текущий преподаватель-владелец, `user` — ID студента. Это учебная бизнес-проверка, а не аутентификация.

## Список операций

| Метод | Маршрут | Назначение |
|---|---|---|
| POST | /users | Регистрация |
| GET | /users | Список пользователей |
| GET/PUT/DELETE | /users/{id} | Получение, изменение, удаление пользователя |
| GET/PUT | /users/{id}/profile | Получение, создание/изменение профиля |
| GET | /users/{id}/courses | Записи студента |
| GET | /users/{id}/assignments | Отправленные работы |
| GET | /users/{id}/quiz-results | Результаты тестов |
| GET/POST | /categories | Категории |
| GET/POST | /tags | Теги |
| GET/POST | /courses | Список (фильтр categoryId), создание |
| GET | /courses/{id} | Курс со структурой, уроками и заданиями |
| PUT/DELETE | /courses/{id}?teacherId=T | Редактирование / удаление |
| POST | /courses/{id}/modules?teacherId=T | Добавление модуля |
| PUT/DELETE | /modules/{id}?teacherId=T | Изменение / удаление модуля |
| POST | /modules/{id}/lessons?teacherId=T | Добавление урока |
| PUT/DELETE | /lessons/{id}?teacherId=T | Изменение / удаление урока |
| PUT/DELETE | /courses/{id}/tags/{tagId}?teacherId=T | Привязка / отвязка тега |
| POST/DELETE | /courses/{id}/enroll?user=S | Запись / отписка |
| PUT | /courses/{id}/complete?user=S&teacherId=T | Завершить курс |
| GET | /courses/{id}/students | Список записанных |
| POST | /lessons/{id}/assignments?teacherId=T | Создать задание |
| GET | /assignments/{id} | Задание |
| PUT/DELETE | /assignments/{id}?teacherId=T | Изменить / удалить задание |
| POST | /assignments/{id}/submit | Сдать работу |
| GET | /assignments/{id}/submissions?teacherId=T | Решения по заданию |
| PUT | /submissions/{id}/grade?teacherId=T | Оценить работу |
| POST | /modules/{id}/quiz?teacherId=T | Создать тест |
| GET | /quizzes/{id} | Вопросы и варианты без правильных ответов |
| DELETE | /quizzes/{id}?teacherId=T | Удаление теста без попыток |
| POST | /quizzes/{id}/take | Прохождение теста |
| GET | /quizzes/{id}/results?teacherId=T | Результаты по тесту |
| GET | /courses/{id}/quiz-results?teacherId=T | Результаты по курсу |
| GET/POST | /courses/{id}/reviews | Просмотр / добавление отзывов |

## Примеры JSON

Примеры предполагают чистую БД или подстановку фактических ID из ответа. Используйте curl, Postman или HTTP Client IntelliJ.

### Регистрация

```bash
curl -X POST http://localhost:8080/api/users -H 'Content-Type: application/json' \
 -d '{"name":"Teacher","email":"newteacher@example.test","role":"TEACHER"}'
curl -X POST http://localhost:8080/api/users -H 'Content-Type: application/json' \
 -d '{"name":"Student","email":"newstudent@example.test","role":"STUDENT"}'
curl -X POST http://localhost:8080/api/categories -H 'Content-Type: application/json' \
 -d '{"name":"Java programming"}'
```

Пример ответа (201 Created): `{"id":1,"name":"Teacher","email":"newteacher@example.test","role":"TEACHER"}`. Профиль: PUT /users/1/profile с `{"bio":"Преподаватель","avatarUrl":null}`.

### Создание курса и контента

```bash
curl -X POST http://localhost:8080/api/courses -H 'Content-Type: application/json' \
 -d '{"title":"JPA","description":"Introduction","categoryId":1,"teacherId":1,"duration":24,"startDate":"2027-01-10"}'
curl -X POST 'http://localhost:8080/api/courses/1/modules?teacherId=1' -H 'Content-Type: application/json' \
 -d '{"title":"ORM","orderIndex":1,"description":"Entities"}'
curl -X POST 'http://localhost:8080/api/modules/1/lessons?teacherId=1' -H 'Content-Type: application/json' \
 -d '{"title":"Entity","content":"JPA annotations","videoUrl":null}'
curl http://localhost:8080/api/courses/1
```

Ответ GET содержит поля `course` и `modules`. Вложенные поля `lessons`, `assignments` и `quizId` позволяют найти ID для следующих операций. Изменение Course/Module/Lesson выполняется PUT с тем же JSON.

### Запись и работа

```bash
curl -X POST 'http://localhost:8080/api/courses/1/enroll?user=2'
curl -X POST 'http://localhost:8080/api/lessons/1/assignments?teacherId=1' -H 'Content-Type: application/json' \
 -d '{"title":"Homework","description":"Create entity","dueDate":null,"maxScore":100}'
curl -X POST http://localhost:8080/api/assignments/1/submit -H 'Content-Type: application/json' \
 -d '{"studentId":2,"content":"My solution"}'
curl -X PUT 'http://localhost:8080/api/submissions/1/grade?teacherId=1' -H 'Content-Type: application/json' \
 -d '{"score":90,"feedback":"Good","accepted":true}'
curl http://localhost:8080/api/users/2/assignments
```

dueDate при необходимости — ISO LocalDateTime, например "2027-01-30T18:00:00". Статусы: SUBMITTED, REVIEWED, ACCEPTED. Если accepted=false, статус REVIEWED.

### Тестирование

```bash
curl -X POST 'http://localhost:8080/api/modules/1/quiz?teacherId=1' -H 'Content-Type: application/json' \
 -d '{"title":"ORM test","timeLimit":10,"questions":[{"text":"JPA entity annotation?","type":"SINGLE_CHOICE","options":[{"text":"@Entity","correct":true},{"text":"@Service","correct":false}]},{"text":"JPA relations?","type":"MULTIPLE_CHOICE","options":[{"text":"@OneToMany","correct":true},{"text":"@ManyToOne","correct":true},{"text":"@Value","correct":false}]}]}'
curl http://localhost:8080/api/quizzes/1
```

Из ответа получите ID вопросов и вариантов. В примере ID вопросов 1, 2; правильных вариантов 1, 3, 4. Реальные ID могут отличаться.

```bash
curl -X POST http://localhost:8080/api/quizzes/1/take -H 'Content-Type: application/json' \
 -d '{"studentId":2,"answers":{"1":[1],"2":[3,4]}}'
curl http://localhost:8080/api/users/2/quiz-results
```

score — количество верно отвеченных вопросов (2 в примере); отсутствие ответа считается ошибкой. Для MULTIPLE_CHOICE набор выбранных вариантов должен в точности совпадать с набором правильных.

### Отзыв

```bash
curl -X PUT 'http://localhost:8080/api/courses/1/complete?user=2&teacherId=1'
curl -X POST http://localhost:8080/api/courses/1/reviews -H 'Content-Type: application/json' \
 -d '{"studentId":2,"rating":5,"comment":"Good course"}'
```

### Ошибки

- 200 — чтение и обновление.
- 201 — создание.
- 204 — удаление без тела.
- 400 — некорректный JSON, параметры, оценка/тип ответа и другие проверки.
- 403 — неподходящая роль, не владелец, нет активной записи и т. п.
- 404 — объект не найден.
- 409 — повторная запись/решение, конфликт целостности, запрет удаления.

Пример JSON при запросе несуществующего курса:

```json
{"status":404,"message":"Course not found: 999999","timestamp":"2026-12-26T10:00:00Z"}
```
