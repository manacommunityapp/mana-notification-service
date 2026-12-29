package com.manacommunity.notification.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.manacommunity.common.exception.InvalidInputException;
import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.common.model.Community;
import com.manacommunity.common.user.model.AppUser;
import com.manacommunity.common.user.repository.AppUserRepository;
import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.notification.controller.UnifiedNotificationController;
import com.manacommunity.notification.dto.NotificationDtos.NotificationPreferenceDto;
import com.manacommunity.notification.engine.NotificationRecipientResolver;
import com.manacommunity.notification.engine.NotificationRule;
import com.manacommunity.notification.event.DomainEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Optional;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Society 1 must never reach society 2, and everyone in society 1 must be reached. */
@ExtendWith(MockitoExtension.class)
class CommunityAlertScopeTest {

    private static final NotificationRule TO_COMMUNITY = NotificationRule.builder().defaultTargetType("COMMUNITY").build();

    @Mock private AppUserRepository users;
    @Mock private UnifiedNotificationService service;
    @Mock private LoggedInUserService loggedInUsers;

    private static AppUser user(long id, long communityId, String role, String tower) {
        AppUser user = new AppUser();
        user.setId(id);
        user.setCommunity(Community.builder().id(communityId).build());
        user.setRole(role);
        user.setTower(tower);
        return user;
    }

    private List<Long> resolve(DomainEvent event) {
        return new NotificationRecipientResolver(users).resolveRecipients(event, TO_COMMUNITY);
    }

    @Test
    void communityAlertReachesEveryActiveMemberOfThatSocietyOnly() {
        when(users.findByCommunityIdAndIsActiveTrue(1L)).thenReturn(
                LongStream.rangeClosed(1, 450).mapToObj(id -> user(id, 1, "RESIDENT", "A")).toList());

        assertThat(resolve(DomainEvent.builder().communityId(1L).build())).hasSize(450);
        verify(users, never()).findAll();
    }

    @Test
    void towerAndRoleAlertsStayInsideTheSociety() {
        when(users.findByCommunityIdAndIsActiveTrue(1L)).thenReturn(List.of(
                user(1, 1, "RESIDENT", "A"), user(2, 1, "RESIDENT, SECURITY", "B"), user(3, 1, "RESIDENT", null)));

        assertThat(resolve(DomainEvent.builder().communityId(1L).targetType("TOWER").targetId("a").build()))
                .containsExactly(1L);
        assertThat(resolve(DomainEvent.builder().communityId(1L).targetType("ROLE").targetId("security").build()))
                .containsExactly(2L);
    }

    @Test
    void flatAlertMatchesFlatAndBlockPrefixInsideSociety() {
        AppUser a402 = user(10, 1, "RESIDENT", "A");
        a402.setBlock("A");
        a402.setFlatNo("402");
        AppUser b402 = user(11, 1, "RESIDENT", "B");
        b402.setBlock("B");
        b402.setFlatNo("402");
        AppUser other = user(12, 1, "RESIDENT", "A");
        other.setBlock("A");
        other.setFlatNo("501");
        when(users.findByCommunityIdAndIsActiveTrue(1L)).thenReturn(List.of(a402, b402, other));

        assertThat(resolve(DomainEvent.builder().communityId(1L).targetType("FLAT").targetId("402").build()))
                .containsExactly(10L, 11L);
        assertThat(resolve(DomainEvent.builder().communityId(1L).targetType("FLAT").targetId("a-402").build()))
                .containsExactly(10L);
    }

    @Test
    void alertWithoutASocietyIsRefused() {
        assertThatThrownBy(() -> resolve(DomainEvent.builder().build())).isInstanceOf(InvalidInputException.class);
    }

    @Test
    void adminCannotAlertAnotherSocietyOrItsResident() {
        AppUser admin = user(9, 1, "ADMIN", "A");
        UserPrincipal principal = new UserPrincipal(9L, "admin@mana.test", "hash",
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")), admin);
        UnifiedNotificationController controller = new UnifiedNotificationController(service, loggedInUsers);

        assertThatThrownBy(() -> controller.handleDomainEvent(
                DomainEvent.builder().communityId(2L).build(), principal, null))
                .isInstanceOf(UnauthorizedActionException.class);

        when(loggedInUsers.findUserById(77L)).thenReturn(Optional.of(user(77, 2, "RESIDENT", "A")));
        assertThatThrownBy(() -> controller.handleDomainEvent(
                DomainEvent.builder().directRecipientUserId(77L).build(), principal, null))
                .isInstanceOf(UnauthorizedActionException.class);
        assertThatThrownBy(() -> controller.handleDomainEvent(
                DomainEvent.builder().targetId("77").build(), principal, null))
                .isInstanceOf(UnauthorizedActionException.class);
        verify(service, never()).handleDomainEvent(any());

        DomainEvent own = DomainEvent.builder().build();
        controller.handleDomainEvent(own, principal, null);
        assertThat(own.getCommunityId()).isEqualTo(1L);
        verify(service).handleDomainEvent(own);
    }

    @Test
    void savedPreferenceIsReturnedAsIsEnabled() {
        JsonNode json = new ObjectMapper().valueToTree(NotificationPreferenceDto.builder().isEnabled(false).build());
        assertThat(json.path("isEnabled").isBoolean()).as(json.toString()).isTrue();
    }
}
