package com.nook.widgets.data

import android.service.notification.NotificationListenerService

/** Required so MediaSessionManager.getActiveSessions can be queried. */
class MediaNotificationListener : NotificationListenerService()
