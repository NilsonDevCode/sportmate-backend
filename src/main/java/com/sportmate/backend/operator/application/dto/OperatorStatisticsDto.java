package com.sportmate.backend.operator.application.dto;

public record OperatorStatisticsDto(long citizens, long municipalAdmins, long enabledAccounts,
        long activeTownHalls, long sports, long upcomingEvents, long upcomingRegistrations,
        long pendingReconfirmations, long activeSessions, long pendingPushNotifications) {
}
