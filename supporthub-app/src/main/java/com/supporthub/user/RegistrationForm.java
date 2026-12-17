package com.supporthub.user;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Data captured by the sign-up page.
 */
public record RegistrationForm(
        @NotBlank @Email(message = "Enter a valid email address") String email,
        @NotBlank(message = "Tell us your name") @Size(max = 80) String displayName,
        @Size(min = 12, max = 128, message = "Use at least 12 characters") String password,
        String confirmPassword) {

    /** A cross-field rule: Bean Validation calls this "is" method as a property. */
    @AssertTrue(message = "Passwords do not match")
    public boolean isPasswordConfirmed() {
        return password != null && password.equals(confirmPassword);
    }

    public static RegistrationForm blank() {
        return new RegistrationForm("", "", "", "");
    }
}
