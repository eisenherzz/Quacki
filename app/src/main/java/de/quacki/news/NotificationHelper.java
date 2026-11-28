package de.quacki.news;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.util.Log;

import java.util.List;

public class NotificationHelper {

    private static final String TAG = "Quacki";

    private static final String CHANNEL_ID = "quacki_news";
    private static final String GROUP_KEY = "quacki_news_group";

    private static final int SUMMARY_ID = 9998;

    private static final String NEWS_URL =
            "https://baedle.com/neuigkeiten/";

    public static void createChannel(Context context) {

        if (Build.VERSION.SDK_INT < 26) {
            return;
        }

        NotificationChannel channel =
                new NotificationChannel(
                        CHANNEL_ID,
                        "Quacki Neuigkeiten",
                        NotificationManager.IMPORTANCE_DEFAULT
                );

        channel.setDescription(
                "Benachrichtigungen über neue Nachrichten"
        );

        NotificationManager manager =
                context.getSystemService(NotificationManager.class);

        if (manager != null) {
            manager.createNotificationChannel(channel);
        }
    }

    public static void showNewArticles(
            Context context,
            List<NewsItem> articles) {

        if (articles == null || articles.isEmpty()) {
            return;
        }

        if (Build.VERSION.SDK_INT >= 33 &&
                context.checkSelfPermission(
                        Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "Benachrichtigungsberechtigung fehlt");
            return;
        }

        createChannel(context);

        NotificationManager manager =
                (NotificationManager)
                        context.getSystemService(
                                Context.NOTIFICATION_SERVICE
                        );

        if (manager == null) {
            return;
        }

        int count = 0;

        for (NewsItem article : articles) {

            if (article == null || !isValidUrl(article.url)) {
                continue;
            }

            try {

                Intent intent =
                        new Intent(context, MainActivity.class);

                intent.putExtra("url", article.url);

                intent.setFlags(
                        Intent.FLAG_ACTIVITY_CLEAR_TOP |
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                );

                PendingIntent pendingIntent =
                        PendingIntent.getActivity(
                                context,
                                article.id.hashCode(),
                                intent,
                                PendingIntent.FLAG_UPDATE_CURRENT |
                                PendingIntent.FLAG_IMMUTABLE
                        );

                Notification.Builder notification =
                        createBuilder(context);

                notification
                        .setSmallIcon(R.drawable.ic_notification)
                        .setContentTitle(
                                article.title != null &&
                                !article.title.isEmpty()
                                        ? article.title
                                        : "Neue Nachricht"
                        )
                        .setContentText(
                                article.summary != null
                                        ? article.summary
                                        : ""
                        )
                        .setStyle(
                                new Notification.BigTextStyle()
                                        .bigText(
                                                article.summary != null
                                                        ? article.summary
                                                        : ""
                                        )
                        )
                        .setContentIntent(pendingIntent)
                        .setAutoCancel(true)
                        .setGroup(GROUP_KEY);

                int notificationId =
                        0x40000000 |
                        (article.id.hashCode() & 0x3fffffff);

                manager.notify(
                        notificationId,
                        notification.build()
                );

                count++;

            } catch (Exception e) {

                Log.e(TAG,
                        "Benachrichtigung fehlgeschlagen", e);
            }
        }

        if (count == 0) {
            return;
        }

        try {

            Intent intent =
                    new Intent(context, MainActivity.class);

            intent.putExtra("url", NEWS_URL);

            PendingIntent pendingIntent =
                    PendingIntent.getActivity(
                            context,
                            SUMMARY_ID,
                            intent,
                            PendingIntent.FLAG_UPDATE_CURRENT |
                            PendingIntent.FLAG_IMMUTABLE
                    );

            Notification.Builder summary =
                    createBuilder(context);

            summary
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle("Quacki Neuigkeiten")
                    .setContentText(
                            count + " neue Nachrichten"
                    )
                    .setStyle(
                            new Notification.InboxStyle()
                                    .setSummaryText("Quacki")
                    )
                    .setGroup(GROUP_KEY)
                    .setGroupSummary(true)
                    .setContentIntent(pendingIntent)
                    .setAutoCancel(true);

            manager.notify(SUMMARY_ID, summary.build());

        } catch (Exception e) {

            Log.e(TAG,
                    "Zusammenfassung fehlgeschlagen", e);
        }
    }

    private static boolean isValidUrl(String url) {

        if (url == null || url.isEmpty()) {
            return false;
        }

        try {

            Uri uri = Uri.parse(url);

            String host = uri.getHost();

            return "https".equalsIgnoreCase(uri.getScheme())
                    && host != null
                    && (
                        host.equalsIgnoreCase("baedle.com")
                        || host.toLowerCase().endsWith(".baedle.com")
                    );

        } catch (Exception e) {

            return false;
        }
    }

    private static Notification.Builder createBuilder(
            Context context) {

        if (Build.VERSION.SDK_INT >= 26) {
            return new Notification.Builder(context, CHANNEL_ID);
        }

        return new Notification.Builder(context)
                .setPriority(Notification.PRIORITY_DEFAULT);
    }
}
