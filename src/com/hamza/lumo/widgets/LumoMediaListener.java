package com.hamza.lumo.widgets;

import android.content.ComponentName;
import android.content.Context;
import android.graphics.Bitmap;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.List;

/** Reads the current song for the music widget. It only works after the user allows notification access. */
public class LumoMediaListener extends NotificationListenerService {

    static final class NowPlaying {
        String title;
        String pkg;
        String artist;
        Bitmap art;
        boolean playing;
    }

    private static volatile NowPlaying sCurrent;
    private MediaController mController;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Runnable mPublish = this::publish;

    private final MediaController.Callback mCallback = new MediaController.Callback() {
        @Override
        public void onMetadataChanged(MediaMetadata metadata) {
            schedule();
        }

        @Override
        public void onPlaybackStateChanged(PlaybackState state) {
            schedule();
        }
    };

    private final MediaSessionManager.OnActiveSessionsChangedListener mSessions = this::bind;

    static NowPlaying nowPlaying() {
        return sCurrent;
    }

    public static boolean isGranted(Context context) {
        String enabled = null;
        try {
            enabled = Settings.Secure.getString(context.getContentResolver(), "enabled_notification_listeners");
        } catch (SecurityException ignored) {
            // Treated as not granted.
        }
        return enabled != null && enabled.contains(context.getPackageName());
    }

    @Override
    public void onListenerConnected() {
        try {
            MediaSessionManager msm = (MediaSessionManager) getSystemService(MEDIA_SESSION_SERVICE);
            ComponentName me = new ComponentName(this, LumoMediaListener.class);
            msm.addOnActiveSessionsChangedListener(mSessions, me);
            bind(msm.getActiveSessions(me));
        } catch (SecurityException ignored) {
            // Access was removed again.
        }
    }

    @Override
    public void onListenerDisconnected() {
        MediaSessionManager msm = (MediaSessionManager) getSystemService(MEDIA_SESSION_SERVICE);
        if (msm != null) {
            try {
                msm.removeOnActiveSessionsChangedListener(mSessions);
            } catch (SecurityException ignored) {
            }
        }
        bind(null);
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
    }

    private void bind(List<MediaController> controllers) {
        if (mController != null) mController.unregisterCallback(mCallback);
        mController = controllers != null && !controllers.isEmpty() ? controllers.get(0) : null;
        if (mController != null) mController.registerCallback(mCallback);
        schedule();
    }

    /** Several callbacks arrive together when a song changes, so redraw once. */
    private void schedule() {
        mHandler.removeCallbacks(mPublish);
        mHandler.postDelayed(mPublish, 300);
    }

    private void publish() {
        NowPlaying np = null;
        if (mController != null) {
            MediaMetadata m = mController.getMetadata();
            if (m != null) {
                np = new NowPlaying();
                np.pkg = mController.getPackageName();
                np.title = m.getString(MediaMetadata.METADATA_KEY_TITLE);
                np.artist = m.getString(MediaMetadata.METADATA_KEY_ARTIST);
                Bitmap art = m.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
                if (art == null) art = m.getBitmap(MediaMetadata.METADATA_KEY_ART);
                if (art != null && !art.isRecycled() && art.getWidth() > 0 && art.getHeight() > 0) {
                    try {
                        np.art = Bitmap.createScaledBitmap(art, 120, 120, true);
                    } catch (IllegalArgumentException ignored) {
                    }
                }
                PlaybackState ps = mController.getPlaybackState();
                np.playing = ps != null && ps.getState() == PlaybackState.STATE_PLAYING;
            }
        }
        sCurrent = np;
        LumoWidgets.updateMusic(this);
    }
}
