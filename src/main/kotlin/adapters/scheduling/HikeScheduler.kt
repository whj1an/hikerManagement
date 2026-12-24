package adapters.scheduling

import application.services.EmailService
import application.usecases.implementation.RunHikeJobsImpl
import domain.notifications.NotificationsFacade
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import java.time.Clock

@Component
class HikeScheduler(
    private val jobs: RunHikeJobsImpl,
    private val notifications: NotificationsFacade,
    private val email: EmailService,
    private val clock: Clock,
) {
    @Scheduled(fixedDelayString = "\${carhms.jobs.close-delay-ms:30000}")
    fun closeHikes() {
        jobs.closeDue()
    }

    @Scheduled(cron = "\${carhms.jobs.reminder-cron:0 0 9 * * *}", zone = "America/Toronto")
    fun remindHikers() {
        jobs.remindDue()
    }

    @Scheduled(fixedDelayString = "\${carhms.jobs.mail-delay-ms:10000}")
    fun deliverNotifications() {
        for (notification in notifications.due(clock.instant())) {
            if (!notifications.readyForDispatch(notification.id, clock.instant())) continue
            val error = email.send(notification.recipient, notification.content)
            notifications.recordAttempt(notification.id, error == null, error, clock.instant())
        }
    }
}
