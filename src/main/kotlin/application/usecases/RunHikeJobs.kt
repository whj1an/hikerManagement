package application.usecases

import application.common.ActorContext
import application.common.CommandResult

data class HikeJobResult(val eligible: Int, val changed: Int, val rejected: Int)

interface RunHikeJobs {
    fun closeDue(actor: ActorContext): CommandResult<HikeJobResult>
    fun remindDue(actor: ActorContext): CommandResult<HikeJobResult>
}
