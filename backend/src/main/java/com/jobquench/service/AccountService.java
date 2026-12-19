package com.jobquench.service;

import com.jobquench.dto.AuthDtos.UserSummary;
import com.jobquench.dto.FileDownload;
import com.jobquench.entity.User;
import com.jobquench.exception.ResourceNotFoundException;
import com.jobquench.exception.UnauthorizedException;
import com.jobquench.repository.UserRepository;
import com.jobquench.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** Profile picture and notification preferences of the signed-in user. */
@Service
@RequiredArgsConstructor
public class AccountService {
    private final UserRepository users;
    private final FileStorageService storage;
    private final AuditService audit;

    private User current() {
        return users.findById(SecurityUtils.currentUserId()).orElseThrow(() -> new UnauthorizedException("Authentication required"));
    }

    @Transactional
    public UserSummary uploadAvatar(MultipartFile file) {
        User user = current();
        String stored = storage.store(file, "avatars", FileStorageService.IMAGES);
        String old = user.getAvatarPath();
        user.setAvatarPath(stored);
        users.save(user);
        if (old != null) storage.delete(old);
        audit.log("AVATAR_UPDATED", "User", user.getId(), null);
        return UserSummary.from(user);
    }

    @Transactional
    public UserSummary removeAvatar() {
        User user = current();
        if (user.getAvatarPath() != null) {
            storage.delete(user.getAvatarPath());
            user.setAvatarPath(null);
            users.save(user);
        }
        return UserSummary.from(user);
    }

    @Transactional(readOnly = true)
    public FileDownload avatarOf(Long userId) {
        User user = users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!user.hasAvatar()) throw new ResourceNotFoundException("No profile picture");
        return new FileDownload(storage.load(user.getAvatarPath()), "avatar", FileStorageService.contentTypeFor(user.getAvatarPath()));
    }

    @Transactional
    public UserSummary setEmailNotifications(boolean enabled) {
        User user = current();
        user.setEmailNotifications(enabled);
        return UserSummary.from(users.save(user));
    }
}
