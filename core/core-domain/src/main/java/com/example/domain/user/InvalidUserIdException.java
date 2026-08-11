package com.example.domain.user;

import com.example.domain.shared.DomainException;

public class InvalidUserIdException extends DomainException {

    public InvalidUserIdException() {
        super("USER_INVALID_ID", "User id must be a valid UUID");
    }
}
