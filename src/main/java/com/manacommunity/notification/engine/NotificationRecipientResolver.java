package com.manacommunity.notification.engine;

import com.manacommunity.common.exception.InvalidInputException;
import com.manacommunity.common.user.model.AppUser;
import com.manacommunity.common.user.repository.AppUserRepository;
import com.manacommunity.notification.event.DomainEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/** Works out who an event is for. Everyone but a directly named user is looked up inside the event's society. */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationRecipientResolver {

    private final AppUserRepository userRepository;

    public List<Long> resolveRecipients(DomainEvent event, NotificationRule rule) {
        if (event.getDirectRecipientUserId() != null) {
            return List.of(event.getDirectRecipientUserId());
        }

        String targetType = event.getTargetType() != null ? event.getTargetType() : rule.getDefaultTargetType();
        String targetId = event.getTargetId() == null || event.getTargetId().isBlank()
                ? null : event.getTargetId().trim();

        return switch (targetType == null ? "" : targetType.toUpperCase(Locale.ROOT)) {
            case "DIRECT_USER" -> directUser(targetId);
            case "TOWER" -> targetId == null ? List.of()
                    : activeMembers(event, u -> u.getTower() != null && targetId.equalsIgnoreCase(u.getTower().trim()));
            case "FLAT" -> targetId == null ? List.of()
                    : activeMembers(event, u -> matchesFlat(u, targetId));
            case "ROLE" -> targetId == null ? List.of() : activeMembers(event, u -> u.hasRole(targetId));
            case "COMMUNITY" -> activeMembers(event, u -> true);
            default -> {
                log.warn("Unknown targetType: {}", targetType);
                yield List.of();
            }
        };
    }

    private static boolean matchesFlat(AppUser user, String targetId) {
        String flatNo = user.getFlatNo() == null ? null : user.getFlatNo().trim();
        if (flatNo == null || flatNo.isEmpty()) {
            return false;
        }
        if (targetId.equalsIgnoreCase(flatNo)) {
            return true;
        }
        String block = user.getBlock() == null ? null : user.getBlock().trim();
        if (block != null && !block.isEmpty() && targetId.equalsIgnoreCase(block + "-" + flatNo)) {
            return true;
        }
        String tower = user.getTower() == null ? null : user.getTower().trim();
        return tower != null && !tower.isEmpty() && targetId.equalsIgnoreCase(tower + "-" + flatNo);
    }

    private static List<Long> directUser(String targetId) {
        try {
            return targetId == null ? List.of() : List.of(Long.parseLong(targetId));
        } catch (NumberFormatException e) {
            return List.of();
        }
    }

    private List<Long> activeMembers(DomainEvent event, Predicate<AppUser> which) {
        if (event.getCommunityId() == null) {
            // Without a society there is no safe audience, and quietly alerting nobody would hide the mistake.
            throw new InvalidInputException("communityId is required to notify a community, tower or role");
        }
        return userRepository.findByCommunityIdAndIsActiveTrue(event.getCommunityId()).stream()
                .filter(which).map(AppUser::getId).toList();
    }
}
