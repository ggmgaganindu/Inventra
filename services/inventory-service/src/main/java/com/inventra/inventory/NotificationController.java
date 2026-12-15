package com.inventra.inventory;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/inventory/notifications")
class NotificationController {
    private final Notifications notifications;

    NotificationController(Notifications notifications) { this.notifications = notifications; }

    @GetMapping("/unread")
    List<Notification> unread() { return notifications.findByIsReadFalseOrderByCreatedAtDesc(); }

    @PatchMapping("/{id}/read")
    Notification read(@PathVariable Long id) {
        Notification alert = notifications.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        alert.isRead = true;
        return notifications.save(alert);
    }
}
