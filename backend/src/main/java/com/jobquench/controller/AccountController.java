package com.jobquench.controller;

import com.jobquench.dto.AuthDtos.PreferencesRequest;
import com.jobquench.dto.AuthDtos.UserSummary;
import com.jobquench.service.AccountService;
import com.jobquench.util.DownloadResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AccountController {
    private final AccountService service;

    @PostMapping(value = "/account/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UserSummary uploadAvatar(@RequestParam("file") MultipartFile file) { return service.uploadAvatar(file); }

    @DeleteMapping("/account/avatar")
    public UserSummary removeAvatar() { return service.removeAvatar(); }

    @PutMapping("/account/preferences")
    public UserSummary preferences(@RequestBody PreferencesRequest request) { return service.setEmailNotifications(request.emailNotifications()); }

    /** Any signed-in user may view another user's profile picture (it is shown in lists, chat and directories). */
    @GetMapping("/users/{id}/avatar")
    public ResponseEntity<Resource> avatar(@PathVariable Long id) { return DownloadResponse.of(service.avatarOf(id), true); }
}
