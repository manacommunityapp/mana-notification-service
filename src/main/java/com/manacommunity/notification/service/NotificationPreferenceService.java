package com.manacommunity.notification.service;
import com.manacommunity.notification.dto.NotificationDtos.*;

import com.manacommunity.notification.dto.NotificationDtos.NotificationPreferenceDto;
import com.manacommunity.notification.dto.NotificationDtos.NotificationPreferenceUpdateRequest;

import java.util.List;

public interface NotificationPreferenceService {
    List<NotificationPreferenceDto> getPreferencesForUser(Long userId);
    NotificationPreferenceDto updatePreference(Long userId, NotificationPreferenceUpdateRequest request);
}
