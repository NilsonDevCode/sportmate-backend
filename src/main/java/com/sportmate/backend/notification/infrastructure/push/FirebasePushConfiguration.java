package com.sportmate.backend.notification.infrastructure.push;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import com.sportmate.backend.notification.application.constant.NotificationConstant;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile(NotificationConstant.NON_TEST_PROFILE)
@ConditionalOnProperty(name = NotificationConstant.PUSH_ENABLED, havingValue = NotificationConstant.ENABLED)
public class FirebasePushConfiguration {

    @Bean(destroyMethod = NotificationConstant.APP_DESTROY_METHOD)
    public FirebaseApp pushFirebaseApp(@Value(NotificationConstant.PUSH_PROJECT) String projectId) throws IOException {
        FirebaseOptions options = FirebaseOptions.builder().setCredentials(GoogleCredentials.getApplicationDefault())
                .setProjectId(projectId).setConnectTimeout(NotificationConstant.CONNECT_TIMEOUT_MILLIS)
                .setReadTimeout(NotificationConstant.READ_TIMEOUT_MILLIS).build();
        return FirebaseApp.initializeApp(options, NotificationConstant.FCM_APP);
    }

    @Bean
    public FirebaseMessaging pushMessaging(FirebaseApp pushFirebaseApp) {
        return FirebaseMessaging.getInstance(pushFirebaseApp);
    }
}
