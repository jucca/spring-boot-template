package com.example.domain.user;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("unit")
class UserTest {

    @Test
    void register_creates_user_with_new_id_and_now_timestamp() {
        User user = User.register(new Email("foo@bar.com"), "Foo");

        assertThat(user.id()).isNotNull();
        assertThat(user.email().value()).isEqualTo("foo@bar.com");
        assertThat(user.displayName()).isEqualTo("Foo");
        assertThat(user.createdAt()).isNotNull();
    }

    @Test
    void register_with_blank_display_name_throws() {
        assertThatThrownBy(() -> User.register(new Email("foo@bar.com"), " "))
                .isInstanceOf(InvalidDisplayNameException.class);
    }

    @Test
    void rename_with_blank_throws() {
        User user = User.register(new Email("foo@bar.com"), "Foo");
        assertThatThrownBy(() -> user.rename(" ")).isInstanceOf(InvalidDisplayNameException.class);
    }

    @Test
    void register_with_oversized_display_name_throws() {
        String tooLong = "x".repeat(User.DISPLAY_NAME_MAX_LENGTH + 1);
        assertThatThrownBy(() -> User.register(new Email("foo@bar.com"), tooLong))
                .isInstanceOf(InvalidDisplayNameException.class);
    }

    @Test
    void invalid_user_id_throws() {
        assertThatThrownBy(() -> UserId.of("not-a-uuid")).isInstanceOf(InvalidUserIdException.class);
    }

    @Test
    void invalid_email_throws() {
        assertThatThrownBy(() -> new Email("not-an-email")).isInstanceOf(InvalidEmailException.class);
    }
}
