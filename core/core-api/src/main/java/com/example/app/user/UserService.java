package com.example.app.user;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.app.user.events.UserRegisteredEvent;
import com.example.domain.user.DuplicateEmailException;
import com.example.domain.user.Email;
import com.example.domain.user.User;
import com.example.domain.user.UserId;
import com.example.domain.user.port.UserCache;
import com.example.domain.user.port.UserRepository;

@Service
class UserService implements UserFacade {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository users;
    private final UserCache userCache;
    private final ApplicationEventPublisher events;

    UserService(UserRepository users, UserCache userCache, ApplicationEventPublisher events) {
        this.users = users;
        this.userCache = userCache;
        this.events = events;
    }

    @Override
    @Transactional
    public User register(Email email, String displayName) {
        if (users.existsByEmail(email)) {
            throw new DuplicateEmailException(email);
        }
        User saved = users.save(User.register(email, displayName));
        userCache.put(saved);
        log.atInfo()
                .addKeyValue("userId", saved.id().value())
                .log("user registered");
        events.publishEvent(new UserRegisteredEvent(saved.id().value(), saved.email().value()));
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public User get(UserId id) {
        return userCache.findById(id)
                .or(() -> users.findById(id).map(user -> {
                    userCache.put(user);
                    return user;
                }))
                .orElseThrow(() -> new UserNotFoundException(id));
    }
}
