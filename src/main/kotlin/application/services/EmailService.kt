package application.services

import domain.notifications.MessageContent
import domain.notifications.Recipient

fun interface EmailService {
    /** Returns null on success or a non-blank error code to record for retry. */
    fun send(recipient: Recipient, content: MessageContent): String?
}
