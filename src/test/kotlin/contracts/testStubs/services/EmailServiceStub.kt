// SEG3102 Project. Haojian Wang, 300411829

package contracts.testStubs.services

import application.services.EmailService
import domain.notifications.MessageContent
import domain.notifications.Recipient

class EmailServiceStub : EmailService {
    data class SentEmail(val to: Recipient, val content: MessageContent)

    var available = true
    private val delivered = mutableListOf<SentEmail>()
    val sent: List<SentEmail> get() = delivered.toList()

    /** Records the email and returns null, or returns an error code when the service is unavailable. */
    override fun send(recipient: Recipient, content: MessageContent): String? {
        if (!available) return "EMAIL_UNAVAILABLE"
        delivered.add(SentEmail(recipient, content))
        return null
    }
}
