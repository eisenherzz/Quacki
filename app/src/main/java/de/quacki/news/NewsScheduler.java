package de.quacki.news;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;

public class NewsScheduler {

    private static final int JOB_ID = 1001;

    public static void schedule(Context context) {

        ComponentName service = new ComponentName(
                context,
                NewsJobService.class
        );

        JobInfo job = new JobInfo.Builder(JOB_ID, service)
                .setPeriodic(60 * 60 * 1000L)
                .setRequiredNetworkType(
                        JobInfo.NETWORK_TYPE_ANY
                )
                .setPersisted(true)
                .build();

        JobScheduler scheduler =
                (JobScheduler) context.getSystemService(
                        Context.JOB_SCHEDULER_SERVICE
                );

        scheduler.schedule(job);
    }
}
