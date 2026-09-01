package com.projectflow.notification;

import com.projectflow.entity.Notification;
import com.projectflow.entity.User;
import com.projectflow.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    /** Creates an in-app notification for a user. Kept deliberately simple (no email/push/webhook fan-out). */
    public void notify(User user, String message, String link) {
        Notification n = new Notification();
        n.setUser(user);
        n.setMessage(message);
        n.setLink(link);
        notificationRepository.save(n);
    }
}
