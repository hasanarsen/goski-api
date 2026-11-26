package com.goski.api.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

@Configuration
@Slf4j
public class FirebaseConfig {

    @Bean
    public FirebaseMessaging firebaseMessaging(
            ResourceLoader resourceLoader,
            Environment environment,
            @Value("${app.firebase.credentials-path}") String credentialsPath
    ) {
        Resource credentials = resourceLoader.getResource(credentialsPath);
        if (environment.acceptsProfiles(Profiles.of("test")) || !credentials.exists()) {
            log.warn("Firebase kimlik bilgisi bulunamadı, push bildirimleri devre dışı");
            return null;
        }

        try (var credentialsStream = credentials.getInputStream()) {
            FirebaseApp app = FirebaseApp.getApps().stream()
                    .filter(existingApp -> FirebaseApp.DEFAULT_APP_NAME.equals(existingApp.getName()))
                    .findFirst()
                    .orElseGet(() -> {
                        try {
                            FirebaseOptions options = FirebaseOptions.builder()
                                    .setCredentials(GoogleCredentials.fromStream(credentialsStream))
                                    .build();
                            return FirebaseApp.initializeApp(options);
                        } catch (IOException exception) {
                            throw new FirebaseInitializationException(exception);
                        }
                    });
            return FirebaseMessaging.getInstance(app);
        } catch (IOException | RuntimeException exception) {
            log.warn("Firebase kimlik bilgisi yüklenemedi, push bildirimleri devre dışı", exception);
            return null;
        }
    }

    private static class FirebaseInitializationException extends RuntimeException {

        private FirebaseInitializationException(IOException cause) {
            super(cause);
        }
    }
}
