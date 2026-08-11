package com.example.domain.user;

import com.example.domain.shared.DomainException;

public class InvalidEmailException extends DomainException {

    public InvalidEmailException(String raw) {
        super("USER_INVALID_EMAIL", "Invalid email");
    }
}
