package com.example.app.user;

import com.example.domain.user.Email;
import com.example.domain.user.User;
import com.example.domain.user.UserId;

public interface UserFacade {

    User register(Email email, String displayName);

    User get(UserId id);
}
