package com.example.learningplatform.service;

import com.example.learningplatform.entity.Course;
import com.example.learningplatform.entity.User;
import com.example.learningplatform.enums.UserRole;
import com.example.learningplatform.exception.PlatformException;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Locale;
import java.util.Objects;

final class Checks {
    private Checks() {
    }

    static <T> T get(JpaRepository<T, Long> repo, Long id, String type) {
        if (id == null || id <= 0) throw PlatformException.invalid(type + ": invalid id");
        return repo.findById(id).orElseThrow(() -> PlatformException.missing(type + " not found: " + id));
    }

    static String text(String value, String field, int max) {
        if (value == null || value.isBlank()) throw PlatformException.invalid(field + " is required");
        String result = value.strip();
        if (result.length() > max) throw PlatformException.invalid(field + " is too long (max " + max + ")");
        return result;
    }

    static String optional(String value, String field, int max) {
        return value == null || value.isBlank() ? null : text(value, field, max);
    }

    static String email(String value) {
        String email = text(value, "email", 254).toLowerCase(Locale.ROOT);
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) throw PlatformException.invalid("Invalid email");
        return email;
    }

    static void role(User user, UserRole expected) {
        if (user.getRole() != expected) throw PlatformException.forbidden("Required role: " + expected);
    }

    static void owner(Course course, Long teacherId) {
        if (!Objects.equals(course.getTeacher().getId(), teacherId))
            throw PlatformException.forbidden("Only the course teacher can perform this operation");
    }

    static int positive(Integer value, String field) {
        if (value == null || value <= 0) throw PlatformException.invalid(field + " must be positive");
        return value;
    }
}
