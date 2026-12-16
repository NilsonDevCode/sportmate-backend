package com.sportmate.backend.notification.infrastructure.push;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.MessagingErrorCode;
import com.sportmate.backend.notification.application.constant.NotificationConstant;
import com.sportmate.backend.notification.application.service.PushTransport;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile(NotificationConstant.NON_TEST_PROFILE)
@ConditionalOnProperty(name = NotificationConstant.PUSH_ENABLED, havingValue = NotificationConstant.ENABLED)
public class FirebasePushTransport implements PushTransport {

    private final FirebaseMessaging messaging;

    public FirebasePushTransport(FirebaseMessaging messaging) {
        this.messaging = messaging;
    }

    @Override
    public boolean send(String installationId) {
        try {
            messaging.send(Message.builder().setFid(installationId)
                    .putData(NotificationConstant.SYNC_KEY, NotificationConstant.SYNC_VALUE).build());
            return true;
        } catch (FirebaseMessagingException exception) {
            if (exception.getMessagingErrorCode() == MessagingErrorCode.UNREGISTERED) {
                return false;
            }
            // Do not include an installation ID, payload or provider credentials in logs.
            throw new IllegalStateException(NotificationConstant.PUSH_FAILURE);
        }
    }
}
