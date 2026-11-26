package com.goski.api.service;

import com.google.firebase.messaging.BatchResponse;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.MessagingErrorCode;
import com.google.firebase.messaging.MulticastMessage;
import com.google.firebase.messaging.Notification;
import com.google.firebase.messaging.SendResponse;
import com.goski.api.entity.FcmToken;
import com.goski.api.repository.FcmTokenRepository;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class FirebasePushService {

    private static final int MAX_TOKENS_PER_REQUEST = 500;

    private final ObjectProvider<FirebaseMessaging> messagingProvider;
    private final FcmTokenRepository fcmTokenRepository;

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void kullaniciyaPushGonder(Long kullaniciId, String baslik, String mesaj) {
        cokluPushGonder(List.of(kullaniciId), baslik, mesaj);
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void cokluPushGonder(List<Long> kullaniciIds, String baslik, String mesaj) {
        if (kullaniciIds == null || kullaniciIds.isEmpty()) {
            return;
        }

        try {
            FirebaseMessaging messaging = messagingProvider.getIfAvailable();
            if (messaging == null) {
                return;
            }

            List<String> tokens = fcmTokenRepository.findByKullaniciIdIn(kullaniciIds).stream()
                    .map(FcmToken::getToken)
                    .filter(Objects::nonNull)
                    .distinct()
                    .toList();

            for (int start = 0; start < tokens.size(); start += MAX_TOKENS_PER_REQUEST) {
                List<String> batch = tokens.subList(start, Math.min(start + MAX_TOKENS_PER_REQUEST, tokens.size()));
                gonderVeGecersizTokenlariSil(messaging, batch, baslik, mesaj);
            }
        } catch (RuntimeException exception) {
            log.warn("Firebase push bildirimleri gönderilemedi.", exception);
        }
    }

    private void gonderVeGecersizTokenlariSil(
            FirebaseMessaging messaging,
            List<String> tokens,
            String baslik,
            String mesaj
    ) {
        MulticastMessage push = MulticastMessage.builder()
                .addAllTokens(tokens)
                .setNotification(Notification.builder().setTitle(baslik).setBody(mesaj).build())
                .build();

        try {
            BatchResponse response = messaging.sendEachForMulticast(push);
            List<SendResponse> sendResponses = response.getResponses();
            IntStream.range(0, sendResponses.size()).forEach(index -> {
                SendResponse sendResponse = sendResponses.get(index);
                if (!sendResponse.isSuccessful()) {
                    FirebaseMessagingException exception = sendResponse.getException();
                    log.warn("FCM token'ına push gönderilemedi. hata={}",
                            exception == null ? "bilinmeyen hata" : exception.getMessagingErrorCode());
                    if (exception != null && isInvalidToken(exception)) {
                        silToken(tokens.get(index));
                    }
                }
            });
        } catch (FirebaseMessagingException | RuntimeException exception) {
            log.warn("FCM toplu push isteği başarısız oldu.", exception);
        }
    }

    private boolean isInvalidToken(FirebaseMessagingException exception) {
        MessagingErrorCode errorCode = exception.getMessagingErrorCode();
        return errorCode == MessagingErrorCode.UNREGISTERED
                || errorCode == MessagingErrorCode.INVALID_ARGUMENT;
    }

    private void silToken(String token) {
        try {
            fcmTokenRepository.deleteByToken(token);
        } catch (RuntimeException exception) {
            log.warn("Geçersiz FCM token veritabanından silinemedi.", exception);
        }
    }
}
