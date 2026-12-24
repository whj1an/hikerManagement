// SEG3102 Project. Haojian Wang, 300411829

package contracts.steps

import application.common.CommandResult
import application.common.RejectionCode
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import java.time.LocalDate
import java.time.OffsetDateTime
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Steps shared by several features. */
class CommonSteps(private val world: World) {

    /** Makes the caller an unauthenticated visitor. */
    @Given("the caller is a visitor")
    fun theCallerIsAVisitor() {
        world.caller = Caller.Visitor
    }

    /** Makes the caller the authenticated administrator. */
    @Given("the caller is an authenticated administrator")
    fun theCallerIsAnAdministrator() {
        world.caller = Caller.Admin(world.admin())
    }

    /** Sets the server clock to 09:00 local time on the given date. */
    @Given("server local date is {string}")
    fun serverLocalDateIs(date: String) {
        world.clock.current = world.localNineAm(LocalDate.parse(date))
    }

    /** Sets the server clock to the given time. */
    @Given("server time is {string}")
    fun serverTimeIs(time: String) {
        world.clock.current = OffsetDateTime.parse(time).toInstant()
    }

    /** Makes every email send fail. */
    @Given("the email service is unavailable")
    fun theEmailServiceIsUnavailable() {
        world.email.available = false
    }

    /** Also checks the rejection invariant: no state change event and no queued email. */
    @Then("the command is rejected with {string}")
    fun theCommandIsRejectedWith(code: String) {
        val result = world.result
        assertIs<CommandResult.Rejected>(result, "Expected rejection $code but got $result")
        assertEquals(RejectionCode.valueOf(code), result.code)
        assertTrue(world.eventsSinceCommand().isEmpty(),
            "A rejected command must not change state, but emitted ${world.eventsSinceCommand()}")
        assertTrue(world.notificationsSinceCommand().isEmpty(),
            "A rejected command must not queue emails, but queued ${world.notificationsSinceCommand().map { it.type }}")
    }
}
