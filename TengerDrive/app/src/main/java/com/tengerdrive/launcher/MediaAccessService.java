package com.tengerdrive.launcher;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/** Enables Android's active-media-session access after the user grants Notification access. */
public class MediaAccessService extends NotificationListenerService {
    @Override public void onNotificationPosted(StatusBarNotification sbn) { }
    @Override public void onNotificationRemoved(StatusBarNotification sbn) { }
}
