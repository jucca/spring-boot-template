package com.example.app.user;

import java.net.URI;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.domain.user.Email;
import com.example.domain.user.User;
import com.example.domain.user.UserId;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "User", description = "User registration and lookup")
class UserController {

    private final UserFacade userFacade;

    UserController(UserFacade userFacade) {
        this.userFacade = userFacade;
    }

    @PostMapping
    @Operation(summary = "Register a new user",
            description = "Creates a user with the given email and display name.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Created"),
            @ApiResponse(responseCode = "400", description = "Invalid email or display name",
                    content = @io.swagger.v3.oas.annotations.media.Content),
            @ApiResponse(responseCode = "409", description = "Email already registered",
                    content = @io.swagger.v3.oas.annotations.media.Content)
    })
    ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest req) {
        User user = userFacade.register(new Email(req.email()), req.displayName());
        return ResponseEntity.created(URI.create("/api/v1/users/" + user.id().value()))
                .body(UserResponse.from(user));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a user by id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "400", description = "Invalid user id",
                    content = @io.swagger.v3.oas.annotations.media.Content),
            @ApiResponse(responseCode = "404", description = "User not found",
                    content = @io.swagger.v3.oas.annotations.media.Content)
    })
    UserResponse get(@PathVariable String id) {
        return UserResponse.from(userFacade.get(UserId.of(id)));
    }

    @Schema(name = "RegisterRequest", description = "Payload for POST /api/v1/users")
    record RegisterRequest(
            @Schema(example = "foo@example.com") @NotBlank String email,
            @Schema(example = "Foo")
            @NotBlank
            @Size(max = User.DISPLAY_NAME_MAX_LENGTH)
            String displayName) {}

    @Schema(name = "UserResponse")
    record UserResponse(
            @Schema(example = "a4bdc15b-4d4c-439f-9b31-49f17dbbb28c") String id,
            @Schema(example = "foo@example.com")                     String email,
            @Schema(example = "Foo")                                 String displayName) {
        static UserResponse from(User user) {
            return new UserResponse(user.id().value().toString(), user.email().value(), user.displayName());
        }
    }
}
