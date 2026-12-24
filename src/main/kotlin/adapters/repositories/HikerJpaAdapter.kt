// SEG3102 Project. Haojian Wang, 300411829

package adapters.repositories

import adapters.repositories.converters.HikerJpaConverter
import adapters.repositories.converters.InvitationJpaConverter
import domain.common.ConcurrentUpdateException
import domain.hikers.*
import infrastructure.jpa.dao.HikerJpaRepository
import infrastructure.jpa.dao.InvitationJpaRepository
import infrastructure.jpa.entities.hikers.InvitationJpaEntity
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

/**
 * HikerRepository on PostgreSQL. Reads return detached domain objects; a save checks the
 * expected version and joins the transaction opened by the TransactionRunner.
 */
@Component
class HikerJpaAdapter(private val rows: HikerJpaRepository) : HikerRepository {
    @Transactional(readOnly = true)
    override fun findById(id: HikerId): Hiker? = rows.findById(id.value).orElse(null)?.let(HikerJpaConverter::toDomain)

    @Transactional(readOnly = true)
    override fun findByEmail(email: EmailAddress): Hiker? = rows.findByEmail(email.value)?.let(HikerJpaConverter::toDomain)

    @Transactional
    override fun save(hiker: Hiker, expectedVersion: Long) {
        // Same rule as the D2 stub; the unique constraint uq_hikers_email backs it up under concurrency.
        require(rows.findByEmail(hiker.email.value).let { it == null || it.id == hiker.id.value }) { "Email already used" }
        val row = rows.findById(hiker.id.value).orElse(null)
        if (row == null) {
            if (expectedVersion != 0L) throw ConcurrentUpdateException()
            rows.save(HikerJpaConverter.toNewEntity(hiker))
        } else {
            if (row.version != expectedVersion) throw ConcurrentUpdateException()
            HikerJpaConverter.copyInto(hiker, row)
        }
    }
}

@Component
class InvitationJpaAdapter(private val rows: InvitationJpaRepository) : InvitationRepository {
    @Transactional(readOnly = true)
    override fun findByCode(code: String): Invitation? = rows.findById(code).orElse(null)?.let(InvitationJpaConverter::toDomain)

    @Transactional
    override fun save(invitation: Invitation, expectedVersion: Long) {
        val row = rows.findById(invitation.code).orElse(null)
        if (row == null) {
            if (expectedVersion != 0L) throw ConcurrentUpdateException()
            rows.save(InvitationJpaEntity(invitation.code, invitation.consumedBy?.value))
        } else {
            if (row.version != expectedVersion) throw ConcurrentUpdateException()
            row.consumedBy = invitation.consumedBy?.value
        }
    }
}
