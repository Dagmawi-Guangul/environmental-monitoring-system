package com.environmental.monitoring.dto.auth;

import com.fasterxml.jackson.annotation.JsonAlias;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Login request with username/email and password")
public class LoginRequest {

    @Schema(description = "Username or email address", example = "admin", required = true)
    @NotBlank(message = "Username or email is required")
    @JsonAlias({"username", "email"})
    private String usernameOrEmail;

    @Schema(description = "User password", example = "admin123", required = true)
    @NotBlank(message = "Password is required")
    private String password;

    public LoginRequest() {
    }

    public LoginRequest(String usernameOrEmail, String password) {
        this.usernameOrEmail = usernameOrEmail;
        this.password = password;
    }

    public String getUsernameOrEmail() {
        return usernameOrEmail;
    }

    public void setUsernameOrEmail(String usernameOrEmail) {
        this.usernameOrEmail = usernameOrEmail;
    }

    // Alias setter for compatibility with tests
    public void setUsername(String username) {
        this.usernameOrEmail = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
