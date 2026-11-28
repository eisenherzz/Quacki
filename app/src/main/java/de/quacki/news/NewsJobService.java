package de.quacki.news;

import android.app.job.JobParameters;
import android.app.job.JobService;

public class NewsJobService extends JobService {

    private Thread worker;

    @Override
    public boolean onStartJob(JobParameters params) {

        worker = new Thread(() -> {

            NewsChecker.check(getApplicationContext());

            jobFinished(params, false);
        });

        worker.start();

        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {

        if (worker != null) {
            worker.interrupt();
        }

        return true;
    }
}
