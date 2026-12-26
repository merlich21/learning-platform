package com.example.learningplatform.service;

import com.example.learningplatform.dto.Requests.*;
import com.example.learningplatform.dto.Views;
import com.example.learningplatform.dto.Views.*;
import com.example.learningplatform.entity.*;
import com.example.learningplatform.entity.Module;
import com.example.learningplatform.enums.UserRole;
import com.example.learningplatform.exception.PlatformException;
import com.example.learningplatform.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CatalogService {
    private static final Logger log = LoggerFactory.getLogger(CatalogService.class);
    private final CourseRepository courses;
    private final CategoryRepository categories;
    private final TagRepository tags;
    private final UserRepository users;
    private final ModuleRepository modules;
    private final LessonRepository lessons;
    private final EnrollmentRepository enrollments;
    private final SubmissionRepository submissions;
    private final QuizSubmissionRepository results;
    private final CourseReviewRepository reviews;

    public CatalogService(CourseRepository courses, CategoryRepository categories, TagRepository tags, UserRepository users,
                          ModuleRepository modules, LessonRepository lessons, EnrollmentRepository enrollments,
                          SubmissionRepository submissions, QuizSubmissionRepository results, CourseReviewRepository reviews) {
        this.courses = courses;
        this.categories = categories;
        this.tags = tags;
        this.users = users;
        this.modules = modules;
        this.lessons = lessons;
        this.enrollments = enrollments;
        this.submissions = submissions;
        this.results = results;
        this.reviews = reviews;
    }

    @Transactional
    public NamedView createCategory(String name) {
        name = Checks.text(name, "name", 120);
        if (categories.existsByNameIgnoreCase(name)) throw PlatformException.conflict("Category already exists");
        Category c = new Category();
        c.setName(name);
        return Views.category(categories.save(c));
    }

    public List<NamedView> categories() {
        return categories.findAll().stream().map(Views::category).toList();
    }

    @Transactional
    public NamedView createTag(String name) {
        name = Checks.text(name, "name", 80);
        if (tags.existsByNameIgnoreCase(name)) throw PlatformException.conflict("Tag already exists");
        Tag t = new Tag();
        t.setName(name);
        return Views.tag(tags.save(t));
    }

    public List<NamedView> tags() {
        return tags.findAll().stream().map(Views::tag).toList();
    }

    private void apply(Course c, CourseInput input) {
        User teacher = Checks.get(users, input.teacherId(), "Teacher");
        Checks.role(teacher, UserRole.TEACHER);
        c.setTeacher(teacher);
        c.setCategory(Checks.get(categories, input.categoryId(), "Category"));
        c.setTitle(Checks.text(input.title(), "title", 200));
        c.setDescription(Checks.optional(input.description(), "description", 100000));
        if (input.duration() != null) Checks.positive(input.duration(), "duration");
        c.setDuration(input.duration());
        c.setStartDate(input.startDate());
    }

    @Transactional
    public CourseView createCourse(CourseInput input) {
        Course c = new Course();
        apply(c, input);
        courses.save(c);
        log.info("Created course {}", c.getId());
        return Views.course(c);
    }

    public List<CourseView> list(Long categoryId) {
        return (categoryId == null ? courses.findAll() : courses.findByCategoryId(categoryId))
                .stream().map(Views::course).toList();
    }

    public CourseDetails get(Long id) {
        Course c = courses.findWithModules(id).orElseThrow(() -> PlatformException.missing("Course not found: " + id));
        return Views.details(c);
    }

    @Transactional
    public CourseView updateCourse(Long id, Long teacherId, CourseInput input) {
        Course c = Checks.get(courses, id, "Course");
        Checks.owner(c, teacherId);
        apply(c, input);
        return Views.course(c);
    }

    @Transactional
    public void deleteCourse(Long id, Long teacherId) {
        Course c = Checks.get(courses, id, "Course");
        Checks.owner(c, teacherId);
        if (enrollments.existsByCourseId(id) || submissions.existsByAssignmentLessonModuleCourseId(id)
                || results.existsByQuizModuleCourseId(id) || reviews.existsByCourseId(id))
            throw PlatformException.conflict("Course has enrollments, submissions, results or reviews");
        courses.delete(c);
        courses.flush();
        log.info("Deleted course {}", id);
    }

    @Transactional
    public CourseView attachTag(Long id, Long teacherId, Long tagId) {
        Course course = Checks.get(courses, id, "Course");
        Checks.owner(course, teacherId);
        course.addTag(Checks.get(tags, tagId, "Tag"));
        return Views.course(course);
    }

    @Transactional
    public CourseView detachTag(Long id, Long teacherId, Long tagId) {
        Course course = Checks.get(courses, id, "Course");
        Checks.owner(course, teacherId);
        course.removeTag(Checks.get(tags, tagId, "Tag"));
        return Views.course(course);
    }

    @Transactional
    public ModuleView addModule(Long courseId, Long teacherId, ModuleInput input) {
        Course c = Checks.get(courses, courseId, "Course");
        Checks.owner(c, teacherId);
        int order = Checks.positive(input.orderIndex(), "orderIndex");
        if (modules.existsByCourseIdAndOrderIndex(courseId, order))
            throw PlatformException.conflict("Module order already exists");
        Module m = new Module();
        m.setTitle(Checks.text(input.title(), "title", 200));
        m.setOrderIndex(order);
        m.setDescription(Checks.optional(input.description(), "description", 100000));
        c.addModule(m);
        return Views.module(modules.save(m));
    }

    @Transactional
    public ModuleView updateModule(Long moduleId, Long teacherId, ModuleInput input) {
        Module m = Checks.get(modules, moduleId, "Module");
        Checks.owner(m.getCourse(), teacherId);
        int order = Checks.positive(input.orderIndex(), "orderIndex");
        if (order != m.getOrderIndex() && modules.existsByCourseIdAndOrderIndex(m.getCourse().getId(), order))
            throw PlatformException.conflict("Module order already exists");
        m.setTitle(Checks.text(input.title(), "title", 200));
        m.setOrderIndex(order);
        m.setDescription(Checks.optional(input.description(), "description", 100000));
        return Views.module(m);
    }

    @Transactional
    public LessonView addLesson(Long moduleId, Long teacherId, LessonInput input) {
        Module m = Checks.get(modules, moduleId, "Module");
        Checks.owner(m.getCourse(), teacherId);
        Lesson l = new Lesson();
        applyLesson(l, input);
        m.addLesson(l);
        return Views.lesson(lessons.save(l));
    }

    @Transactional
    public LessonView updateLesson(Long lessonId, Long teacherId, LessonInput input) {
        Lesson l = Checks.get(lessons, lessonId, "Lesson");
        Checks.owner(l.getModule().getCourse(), teacherId);
        applyLesson(l, input);
        return Views.lesson(l);
    }

    private void applyLesson(Lesson l, LessonInput input) {
        l.setTitle(Checks.text(input.title(), "title", 200));
        l.setContent(Checks.text(input.content(), "content", 100000));
        l.setVideoUrl(Checks.optional(input.videoUrl(), "videoUrl", 2048));
    }

    @Transactional
    public void deleteLesson(Long lessonId, Long teacherId) {
        Lesson l = Checks.get(lessons, lessonId, "Lesson");
        Checks.owner(l.getModule().getCourse(), teacherId);
        if (l.getAssignments().stream().anyMatch(a -> !a.getSubmissions().isEmpty()))
            throw PlatformException.conflict("Lesson has submissions");
        l.getModule().getLessons().remove(l);
        lessons.delete(l);
        lessons.flush();
    }

    @Transactional
    public void deleteModule(Long moduleId, Long teacherId) {
        Module m = Checks.get(modules, moduleId, "Module");
        Checks.owner(m.getCourse(), teacherId);
        if (m.getLessons().stream().flatMap(l -> l.getAssignments().stream()).anyMatch(a -> !a.getSubmissions().isEmpty())
                || (m.getQuiz() != null && !m.getQuiz().getQuizSubmissions().isEmpty()))
            throw PlatformException.conflict("Module has submissions or quiz results");
        m.getCourse().getModules().remove(m);
        modules.delete(m);
        modules.flush();
    }
}
