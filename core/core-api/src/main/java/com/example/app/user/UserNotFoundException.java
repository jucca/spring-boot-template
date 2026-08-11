package com.example.app.user;

import com.example.domain.shared.DomainException;
import com.example.domain.user.UserId;

public class UserNotFoundException extends DomainException {

    public UserNotFoundException(UserId id) {
        super("USER_NOT_FOUND", "User not found: " + id.value());
    }
}
