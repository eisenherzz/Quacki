package de.quacki.news;

import android.app.job.JobParameters;
import android.app.job.JobService;
import android.util.Log;

public class NewsJobService extends JobService {

    private Thread worker;

    @Override
    public boolean onStartJob(JobParameters params) {

        worker = new Thread(() -> {

            try {
                NewsChecker.check(getApplicationContext());

            } catch (Exception e) {
                Log.e("Quacki", "Job fehlgeschlagen", e);

            } finally {

                jobFinished(params, false);
            }
        });

        worker.setName("Quacki-NewsJob");
        worker.start();

        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {

        if (worker != null) {
            worker.interrupt();
            worker = null;
        }

        return true;
    }
}
