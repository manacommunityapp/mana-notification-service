package com.manacommunity.notification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class DefaultExpoPushService implements ExpoPushService {

    private final FcmPushDispatcherService fcmPushDispatcher;

    @Override
    public void sendToUser(Long userId, String title, String body, Map<String, Object> data, String channelId) {
        log.info("[Push] Sending to user {}: title='{}', channel='{}'", userId, title, channelId);
        String actionUrl = data != null && data.containsKey("url") ? String.valueOf(data.get("url")) : null;
        fcmPushDispatcher.sendPush(userId, title, body, actionUrl);
    }

    @Override
    public void sendToUsers(List<Long> userIds, String title, String body, Map<String, Object> data, String channelId) {
        if (userIds != null) {
            userIds.forEach(id -> sendToUser(id, title, body, data, channelId));
        }
    }

    @Override
    public void sendToCommunity(Long communityId, String title, String body, Map<String, Object> data, String channelId) {
        log.info("[Push] Broadcast to community {}: title='{}'", communityId, title);
    }

    @Override
    public void notifyNewMessage(Long recipientId, String senderName, String messagePreview, Long conversationId) {
        sendToUser(recipientId, "New message from " + senderName, messagePreview,
                Map.of("type", "chat", "conversationId", conversationId), "chat");
    }

    @Override
    public void notifyOutbid(Long outbidUserId, String newBidderName, long newAmount, String itemTitle, Long auctionId) {
        sendToUser(outbidUserId, "Outbid on " + itemTitle,
                newBidderName + " placed a higher bid of ₹" + newAmount,
                Map.of("type", "auction", "auctionId", auctionId), "default");
    }

    @Override
    public void notifyAuctionWon(Long winnerId, String itemTitle, long finalAmount, Long auctionId) {
        sendToUser(winnerId, "Auction Won: " + itemTitle,
                "Congratulations! You won the auction for ₹" + finalAmount,
                Map.of("type", "auction", "auctionId", auctionId), "default");
    }

    @Override
    public void notifyAuctionSold(Long sellerId, String itemTitle, long finalAmount, String winnerName, Long auctionId) {
        sendToUser(sellerId, "Item Sold: " + itemTitle,
                "Sold to " + winnerName + " for ₹" + finalAmount,
                Map.of("type", "auction", "auctionId", auctionId), "default");
    }

    @Override
    public void notifyNewCommunityEvent(Long communityId, String eventTitle, String venue, Long eventId) {
        sendToCommunity(communityId, "New Event: " + eventTitle,
                "Happening at " + venue,
                Map.of("type", "event", "eventId", eventId), "events");
    }

    @Override
    public void notifyAnnouncement(Long communityId, String title, String body, String priority, Long announcementId) {
        sendToCommunity(communityId, title, body,
                Map.of("type", "announcement", "announcementId", announcementId), "default");
    }

    @Override
    public void notifyNewPost(List<Long> recipientIds, String authorName, String contentPreview, String postType, Long postId) {
        sendToUsers(recipientIds, "New " + postType + " from " + authorName, contentPreview,
                Map.of("type", "post", "postId", postId), "default");
    }

    @Override
    public void notifyMatchStartingSoon(List<Long> playerIds, String matchTitle, String sport, String venue, String scheduledTime, Long matchId) {
        sendToUsers(playerIds, "Match Starting Soon: " + matchTitle,
                sport + " match at " + venue + " at " + scheduledTime,
                Map.of("type", "match", "matchId", matchId), "default");
    }

    @Override
    public void notifyRateYourPlayers(List<Long> participantIds, String matchTitle, Long matchId) {
        sendToUsers(participantIds, "Rate Players: " + matchTitle,
                "How was your match? Rate your teammates and opponents.",
                Map.of("type", "match_rating", "matchId", matchId), "default");
    }

    @Override
    public void notifyMatchCompleted(Long communityId, String matchTitle, String result, Long matchId) {
        sendToCommunity(communityId, "Match Result: " + matchTitle, result,
                Map.of("type", "match_result", "matchId", matchId), "default");
    }

    @Override
    public void notifyBadgeEarned(Long userId, String badgeName, String badgeEmoji, String rarity) {
        sendToUser(userId, "Achievement Unlocked! " + badgeEmoji,
                "You earned the '" + badgeName + "' badge (" + rarity + ")",
                Map.of("type", "badge"), "default");
    }

    @Override
    public void notifyVisitorApproval(Long residentId, String visitorName, String flatNumber, String purpose, Long passId) {
        sendToUser(residentId, "Visitor Arrival: " + visitorName,
                visitorName + " is at the gate for flat " + flatNumber + " (" + purpose + ")",
                Map.of("type", "visitor", "passId", passId), "default");
    }

    @Override
    public void notifyEmergencyAlert(Long communityId, String title, String description, String location) {
        sendToCommunity(communityId, "EMERGENCY: " + title,
                description + " [Location: " + location + "]",
                Map.of("type", "emergency"), "default");
    }

    @Override
    public void notifyMaintenanceDue(Long residentId, String flatNumber, double amount, String dueDate, Long invoiceId) {
        sendToUser(residentId, "Maintenance Due for " + flatNumber,
                "Amount: ₹" + amount + " due by " + dueDate,
                Map.of("type", "finance", "invoiceId", invoiceId), "default");
    }

    @Override
    public void notifyCrmLeadAssigned(Long agentUserId, String leadName, String assignerName, Long leadId) {
        sendToUser(agentUserId, "Lead Assigned: " + leadName,
                "Assigned by " + assignerName,
                Map.of("type", "crm", "leadId", leadId), "default");
    }

    @Override
    public void notifyCrmNewInboundLead(Long agentUserId, String leadName, String portal, Long leadId) {
        sendToUser(agentUserId, "New Inbound Lead: " + leadName,
                "Received via " + portal,
                Map.of("type", "crm", "leadId", leadId), "default");
    }

    @Override
    public void notifyCrmStageChanged(Long agentUserId, String leadName, String newStage, Long leadId) {
        sendToUser(agentUserId, "Lead Stage Changed: " + leadName,
                "Moved to " + newStage,
                Map.of("type", "crm", "leadId", leadId), "default");
    }

    @Override
    public void notifyCrmFollowUpDue(Long agentUserId, String leadName, String followUpNote, Long leadId) {
        sendToUser(agentUserId, "Follow-up Due: " + leadName,
                followUpNote,
                Map.of("type", "crm", "leadId", leadId), "default");
    }
}
