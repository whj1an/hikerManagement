package adapters.services

import application.services.EmailService
import domain.notifications.MessageContent
import domain.notifications.Recipient
import org.springframework.beans.factory.annotation.Value
import org.springframework.mail.MailException
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.stereotype.Component

@Component
class SmtpEmailService(private val sender: JavaMailSender,
    @Value("\${carhms.mail.from:hikes@cairn.example}") private val from: String) : EmailService {
    override fun send(recipient: Recipient, content: MessageContent): String? {
        val message = SimpleMailMessage().apply {
            setFrom(this@SmtpEmailService.from)
            setTo(recipient.email.value)
            setSubject(content.subject)
            setText(content.body)
        }
        return try {
            sender.send(message)
            null
        } catch (_: MailException) {
            "SMTP_DELIVERY_FAILED"
        }
    }
}
