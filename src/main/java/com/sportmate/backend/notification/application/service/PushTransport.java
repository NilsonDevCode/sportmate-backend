package com.sportmate.backend.notification.application.service;

public interface PushTransport {

    /** Returns false only for an unregistered installation. Other failures must be retried. */
    boolean send(String installationId);
}
