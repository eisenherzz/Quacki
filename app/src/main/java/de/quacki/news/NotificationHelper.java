package de.quacki.news;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import java.util.List;

public class NotificationHelper {

    private static final String CHANNEL_ID = "quacki_news";

    private static final String GROUP_KEY = "quacki_news_group";

    public static void createChannel(Context context) {

        if (Build.VERSION.SDK_INT >= 26) {

            NotificationChannel channel =
                    new NotificationChannel(
                            CHANNEL_ID,
                            "Bädle Neuigkeiten",
                            NotificationManager.IMPORTANCE_DEFAULT
                    );

            channel.setDescription(
                    "Neue Nachrichten vom Bädle"
            );

            NotificationManager manager =
                    context.getSystemService(
                            NotificationManager.class
                    );

            manager.createNotificationChannel(channel);
        }
    }

    public static void showNewArticles(
            Context context,
            List<NewsItem> articles) {

        if (Build.VERSION.SDK_INT >= 33 &&
                context.checkSelfPermission(
                        Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        createChannel(context);

        NotificationManager manager =
                (NotificationManager)
                        context.getSystemService(
                                Context.NOTIFICATION_SERVICE
                        );

        Notification.InboxStyle inbox =
                new Notification.InboxStyle();

        for (NewsItem article : articles) {

            Intent intent =
                    new Intent(context, MainActivity.class);

            intent.putExtra("url", article.url);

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
                    .setSmallIcon(R.drawable.ic_launcher)
                    .setContentTitle(article.title)
                    .setContentText(article.summary)
                    .setStyle(
                            new Notification.BigTextStyle()
                                    .bigText(article.summary)
                    )
                    .setContentIntent(pendingIntent)
                    .setAutoCancel(true)
                    .setGroup(GROUP_KEY);

            int notificationId =
                    0x40000000 |
                            (article.id.hashCode() & 0x3fffffff);

            manager.notify(notificationId, notification.build());

            inbox.addLine(article.title);
        }

        if (Build.VERSION.SDK_INT >= 24) {

            Intent intent =
                    new Intent(context, MainActivity.class);

            intent.putExtra(
                    "url",
                    "https://baedle.com/neuigkeiten/"
            );

            PendingIntent pendingIntent =
                    PendingIntent.getActivity(
                            context,
                            9999,
                            intent,
                            PendingIntent.FLAG_UPDATE_CURRENT |
                                    PendingIntent.FLAG_IMMUTABLE
                    );

            Notification.Builder summary =
                    createBuilder(context);

            summary
                    .setSmallIcon(R.drawable.ic_launcher)
                    .setContentTitle("Bädle News")
                    .setContentText(
                            articles.size() +
                                    " neue Neuigkeiten"
                    )
                    .setStyle(
                            inbox.setSummaryText("Bädle e.V.")
                    )
                    .setGroup(GROUP_KEY)
                    .setGroupSummary(true)
                    .setContentIntent(pendingIntent)
                    .setAutoCancel(true);

            manager.notify(9998, summary.build());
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
