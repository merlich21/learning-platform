package com.example.learningplatform.service;

import com.example.learningplatform.dto.Requests.*;
import com.example.learningplatform.dto.Views;
import com.example.learningplatform.dto.Views.*;
import com.example.learningplatform.entity.*;
import com.example.learningplatform.enums.*;
import com.example.learningplatform.exception.PlatformException;
import com.example.learningplatform.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class AssignmentService {
    private static final Logger log = LoggerFactory.getLogger(AssignmentService.class);
    private final AssignmentRepository assignments;
    private final SubmissionRepository submissions;
    private final LessonRepository lessons;
    private final UserRepository users;
    private final EnrollmentService enrollmentService;

    public AssignmentService(AssignmentRepository assignments, SubmissionRepository submissions,
                             LessonRepository lessons, UserRepository users, EnrollmentService enrollmentService) {
        this.assignments = assignments;
        this.submissions = submissions;
        this.lessons = lessons;
        this.users = users;
        this.enrollmentService = enrollmentService;
    }

    @Transactional
    public AssignmentView createAssignment(Long lessonId, Long teacherId, AssignmentInput input) {
        Lesson lesson = Checks.get(lessons, lessonId, "Lesson");
        Checks.owner(lesson.getModule().getCourse(), teacherId);
        Assignment a = new Assignment();
        a.setLesson(lesson);
        apply(a, input);
        lesson.getAssignments().add(a);
        assignments.save(a);
        log.info("Created assignment {}", a.getId());
        return Views.assignment(a);
    }

    public AssignmentView get(Long id) {
        return Views.assignment(Checks.get(assignments, id, "Assignment"));
    }

    @Transactional
    public AssignmentView updateAssignment(Long id, Long teacherId, AssignmentInput input) {
        Assignment a = Checks.get(assignments, id, "Assignment");
        Checks.owner(course(a), teacherId);
        if (a.getMaxScore() != Checks.positive(input.maxScore(), "maxScore") && submissions.existsByAssignmentId(id))
            throw PlatformException.conflict("Cannot change maxScore after submissions");
        apply(a, input);
        return Views.assignment(a);
    }

    private void apply(Assignment a, AssignmentInput input) {
        a.setTitle(Checks.text(input.title(), "title", 200));
        a.setDescription(Checks.text(input.description(), "description", 100000));
        a.setDueDate(input.dueDate());
        a.setMaxScore(Checks.positive(input.maxScore(), "maxScore"));
    }

    @Transactional
    public void deleteAssignment(Long id, Long teacherId) {
        Assignment a = Checks.get(assignments, id, "Assignment");
        Checks.owner(course(a), teacherId);
        if (submissions.existsByAssignmentId(id)) throw PlatformException.conflict("Assignment has submissions");
        a.getLesson().getAssignments().remove(a);
        assignments.delete(a);
    }

    @Transactional
    public SubmissionView submitAssignment(Long studentId, Long assignmentId, String work) {
        Assignment a = Checks.get(assignments, assignmentId, "Assignment");
        User student = Checks.get(users, studentId, "Student");
        Checks.role(student, UserRole.STUDENT);
        enrollmentService.requireActive(course(a).getId(), studentId);
        if (submissions.existsByStudentIdAndAssignmentId(studentId, assignmentId))
            throw PlatformException.conflict("Assignment already submitted");
        LocalDateTime now = LocalDateTime.now();
        if (a.getDueDate() != null && now.isAfter(a.getDueDate()))
            throw PlatformException.invalid("Deadline has passed");
        Submission s = new Submission();
        s.setAssignment(a);
        s.setStudent(student);
        s.setSubmittedAt(now);
        s.setContent(Checks.text(work, "content", 100000));
        s.setStatus(SubmissionStatus.SUBMITTED);
        submissions.save(s);
        log.info("Created submission {}", s.getId());
        return Views.submission(s);
    }

    @Transactional
    public SubmissionView grade(Long submissionId, Long teacherId, GradeInput input) {
        Submission s = Checks.get(submissions, submissionId, "Submission");
        Checks.owner(course(s.getAssignment()), teacherId);
        if (input.score() == null || input.score() < 0 || input.score() > s.getAssignment().getMaxScore())
            throw PlatformException.invalid("Score outside assignment range");
        s.setScore(input.score());
        s.setFeedback(Checks.optional(input.feedback(), "feedback", 100000));
        s.setStatus(Boolean.TRUE.equals(input.accepted()) ? SubmissionStatus.ACCEPTED : SubmissionStatus.REVIEWED);
        log.info("Graded submission {}", submissionId);
        return Views.submission(s);
    }

    public List<SubmissionView> byAssignment(Long assignmentId, Long teacherId) {
        Checks.owner(course(Checks.get(assignments, assignmentId, "Assignment")), teacherId);
        return submissions.findByAssignmentId(assignmentId).stream().map(Views::submission).toList();
    }

    public List<SubmissionView> byStudent(Long studentId) {
        Checks.role(Checks.get(users, studentId, "Student"), UserRole.STUDENT);
        return submissions.findByStudentId(studentId).stream().map(Views::submission).toList();
    }

    private Course course(Assignment a) {
        return a.getLesson().getModule().getCourse();
    }
}
