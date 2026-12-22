package com.manacommunity.notification.service;

import com.manacommunity.common.user.model.AppUser;
import com.manacommunity.common.user.repository.AppUserRepository;
import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.notification.security.NotificationPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class LoggedInUserService {

    private final AppUserRepository userRepository;

    public Optional<AppUser> findUserById(Long userId) {
        return userId != null ? userRepository.findById(userId) : Optional.empty();
    }

    public AppUser resolve(Object principal) {
        if (principal instanceof UserPrincipal up && up.getAppUser() != null) {
            return up.getAppUser();
        }
        if (principal instanceof NotificationPrincipal np) {
            return userRepository.findById(np.getUserId()).orElseGet(() -> {
                AppUser u = new AppUser();
                u.setId(np.getUserId());
                u.setEmail(np.getEmail());
                return u;
            });
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) {
            if (auth.getPrincipal() instanceof UserPrincipal up && up.getAppUser() != null) {
                return up.getAppUser();
            }
            if (auth.getPrincipal() instanceof NotificationPrincipal np) {
                return userRepository.findById(np.getUserId()).orElse(null);
            }
        }
        return null;
    }
}
