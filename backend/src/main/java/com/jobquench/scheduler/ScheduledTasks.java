package com.jobquench.scheduler;

import com.jobquench.service.InterviewService;
import com.jobquench.service.JobService;
import com.jobquench.service.SurveyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Background housekeeping. Each task catches its own errors so one failure never stops the others. */
@Slf4j
@Component
@RequiredArgsConstructor
public class ScheduledTasks {
    private final JobService jobs;
    private final InterviewService interviews;
    private final SurveyService surveys;

    @Scheduled(cron = "${app.scheduler.close-expired-cron:0 */15 * * * *}")
    public void closeExpired() {
        try {
            int jobsClosed = jobs.closeExpiredJobs();
            int surveysClosed = surveys.closeExpired();
            if (jobsClosed + surveysClosed > 0) log.info("Closed {} expired job(s) and {} expired survey(s)", jobsClosed, surveysClosed);
        } catch (Exception e) {
            log.error("Closing expired jobs/surveys failed", e);
        }
    }

    @Scheduled(cron = "${app.scheduler.reminder-cron:0 0 * * * *}")
    public void reminders() {
        try {
            int d = jobs.sendDeadlineReminders();
            int i = interviews.sendReminders();
            if (d + i > 0) log.info("Sent {} deadline reminder(s) and {} interview reminder(s)", d, i);
        } catch (Exception e) {
            log.error("Sending reminders failed", e);
        }
    }
}
