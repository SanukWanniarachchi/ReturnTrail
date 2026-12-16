package lk.nsbm.lostfound.reports.controller;

import java.security.Principal;
import java.util.Map;

import lk.nsbm.lostfound.reports.dto.ChangePasswordRequest;
import lk.nsbm.lostfound.reports.dto.ProfileResponse;
import lk.nsbm.lostfound.reports.dto.UpdateProfileRequest;
import lk.nsbm.lostfound.reports.service.ProfileService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The signed-in student's own account. All routes need a bearer token; the
 * account is always the one in the token, never one named in the request.
 */
@RestController
@RequestMapping("/api/auth/me")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public ProfileResponse me(Principal principal) {
        return profileService.get(principal.getName());
    }

    @PatchMapping
    public ProfileResponse update(Principal principal, @RequestBody UpdateProfileRequest request) {
        return profileService.update(principal.getName(), request);
    }

    @PatchMapping("/password")
    public Map<String, String> changePassword(Principal principal, @RequestBody ChangePasswordRequest request) {
        return profileService.changePassword(principal.getName(), request);
    }
}
