package com.financas.user;

import com.financas.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserProfileService userProfileService;

    public UserController(UserProfileService userProfileService) {
        this.userProfileService = userProfileService;
    }

    @GetMapping("/me")
    public UserResponse getMe(@AuthenticationPrincipal AuthenticatedUser authUser) {
        return userProfileService.getProfile(authUser.userId());
    }

    @PatchMapping("/me")
    public UserResponse updateMe(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @Valid @RequestBody UpdateProfileRequest request) {
        return userProfileService.updateProfile(authUser.userId(), request);
    }
}
