package com.example.learningplatform.service;

import com.example.learningplatform.dto.Requests.*;
import com.example.learningplatform.dto.Views;
import com.example.learningplatform.dto.Views.*;
import com.example.learningplatform.entity.*;
import com.example.learningplatform.exception.PlatformException;
import com.example.learningplatform.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class UserService {
    private static final Logger log = LoggerFactory.getLogger(UserService.class);
    private final UserRepository users;
    private final ProfileRepository profiles;

    public UserService(UserRepository users, ProfileRepository profiles) {
        this.users = users;
        this.profiles = profiles;
    }

    @Transactional
    public UserView register(UserInput input) {
        if (input.role() == null) throw PlatformException.invalid("role is required");
        String email = Checks.email(input.email());
        if (users.existsByEmailIgnoreCase(email)) throw PlatformException.conflict("Email already exists");
        User user = new User();
        user.setName(Checks.text(input.name(), "name", 150));
        user.setEmail(email);
        user.setRole(input.role());
        users.save(user);
        log.info("Registered user {} ({})", user.getId(), user.getRole());
        return Views.user(user);
    }

    public List<UserView> list() {
        return users.findAll().stream().map(Views::user).toList();
    }

    public UserView get(Long id) {
        return Views.user(Checks.get(users, id, "User"));
    }

    @Transactional
    public UserView update(Long id, UserInput input) {
        User user = Checks.get(users, id, "User");
        if (input.role() != user.getRole()) throw PlatformException.invalid("Role cannot be changed");
        String email = Checks.email(input.email());
        if (users.findByEmailIgnoreCase(email).filter(u -> !u.getId().equals(id)).isPresent())
            throw PlatformException.conflict("Email already exists");
        user.setName(Checks.text(input.name(), "name", 150));
        user.setEmail(email);
        return Views.user(user);
    }

    @Transactional
    public void delete(Long id) {
        User u = Checks.get(users, id, "User");
        if (!u.getCoursesTaught().isEmpty() || !u.getEnrollments().isEmpty() || !u.getSubmissions().isEmpty()
                || !u.getQuizSubmissions().isEmpty() || !u.getReviews().isEmpty())
            throw PlatformException.conflict("User has related learning records");
        users.delete(u);
        log.info("Deleted user {}", id);
    }

    @Transactional
    public ProfileView saveProfile(Long userId, ProfileInput input) {
        User user = Checks.get(users, userId, "User");
        Profile p = profiles.findByUserId(userId).orElseGet(Profile::new);
        p.setUser(user);
        user.setProfile(p);
        p.setBio(Checks.optional(input.bio(), "bio", 10000));
        p.setAvatarUrl(Checks.optional(input.avatarUrl(), "avatarUrl", 2048));
        return Views.profile(profiles.save(p));
    }

    public ProfileView getProfile(Long userId) {
        Checks.get(users, userId, "User");
        return profiles.findByUserId(userId).map(Views::profile).orElseThrow(() -> PlatformException.missing("Profile not found"));
    }
}
