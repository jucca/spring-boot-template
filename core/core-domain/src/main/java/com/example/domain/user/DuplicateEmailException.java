package com.example.domain.user;

import java.util.Objects;

import com.example.domain.shared.DomainException;

public class DuplicateEmailException extends DomainException {

    public DuplicateEmailException(Email email) {
        super("USER_EMAIL_ALREADY_REGISTERED", "Email already registered");
        Objects.requireNonNull(email, "email");
    }
}
