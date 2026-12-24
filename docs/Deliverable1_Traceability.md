# Deliverable 1 traceability

All paths below are relative to the repository root. Source use cases are CAR-Req-01 section 3.2. Feature files specify behavior; they have not been bound to step definitions. Each command accepts its dedicated input DTO, with actor/system context supplied separately where required.

| Report use case | Interface / command | Input DTO in application.dtos.queries | Cucumber contract | Main assumptions |
|---|---|---|---|---|
| UC01 | [`BrowseHikes.browseHikes`](../src/main/kotlin/application/usecases/BrowseHikes.kt) | [`HikeSearchDto`](../src/main/kotlin/application/dtos/queries/HikeSearchDto.kt) | [`browseHikes.feature`](../src/test/resources/contracts/browseHikes.feature) | A02, A03, A08, A15 |
| UC02 | [`RegisterHiker.registerHiker`](../src/main/kotlin/application/usecases/RegisterHiker.kt) | [`HikerCreateDto`](../src/main/kotlin/application/dtos/queries/HikerCreateDto.kt) | [`registerHiker.feature`](../src/test/resources/contracts/registerHiker.feature) | A01, A10-A12 |
| UC10 | [`CreateHike.createHike`](../src/main/kotlin/application/usecases/CreateHike.kt) | [`HikeCreateDto`](../src/main/kotlin/application/dtos/queries/HikeCreateDto.kt) | [`createHike.feature`](../src/test/resources/contracts/createHike.feature) | A02, A04-A06, A08, A12 |
| UC05 | [`SignUpForHike.signUpForHike`](../src/main/kotlin/application/usecases/SignUpForHike.kt) | [`SignUpCreateDto`](../src/main/kotlin/application/dtos/queries/SignUpCreateDto.kt) | [`signUpForHike.feature`](../src/test/resources/contracts/signUpForHike.feature) | A02, A05, A07, A08 |
| UC06 | [`CancelSignUp.cancelSignUp`](../src/main/kotlin/application/usecases/CancelSignUp.kt) | [`SignUpCancelDto`](../src/main/kotlin/application/dtos/queries/SignUpCancelDto.kt) | [`cancelSignUp.feature`](../src/test/resources/contracts/cancelSignUp.feature) | A05-A08 |
| UC07 | [`UpdateHiker.updateHiker`](../src/main/kotlin/application/usecases/UpdateHiker.kt) | [`HikerUpdateDto`](../src/main/kotlin/application/dtos/queries/HikerUpdateDto.kt) | [`updateHiker.feature`](../src/test/resources/contracts/updateHiker.feature) | A10, A12, A13, A15 |
| UC07 | [`UpdateHiker.updateMembershipStatus`](../src/main/kotlin/application/usecases/UpdateHiker.kt) | [`MembershipStatusDto`](../src/main/kotlin/application/dtos/queries/MembershipStatusDto.kt) | [`updateMembershipStatus.feature`](../src/test/resources/contracts/updateMembershipStatus.feature) | A10, A12, A13, A15 |
| UC07 | [`UpdateHiker.recordLeaderCertification`](../src/main/kotlin/application/usecases/UpdateHiker.kt) | [`CertificationCreateDto`](../src/main/kotlin/application/dtos/queries/CertificationCreateDto.kt) | [`recordLeaderCertification.feature`](../src/test/resources/contracts/recordLeaderCertification.feature) | A10, A12, A13, A15 |
| UC08 | [`CloseHike.closeHike`](../src/main/kotlin/application/usecases/CloseHike.kt) | none (`hikeId: String`) | [`closeHike.feature`](../src/test/resources/contracts/closeHike.feature) | A05, A06, A15 |
| UC09 | [`SendHikeReminder.sendHikeReminder`](../src/main/kotlin/application/usecases/SendHikeReminder.kt) | none (`hikeId: String`) | [`sendHikeReminder.feature`](../src/test/resources/contracts/sendHikeReminder.feature) | A08, A09, A15 |
| UC11 | [`CancelHike.cancelHike`](../src/main/kotlin/application/usecases/CancelHike.kt) | [`HikeCancelDto`](../src/main/kotlin/application/dtos/queries/HikeCancelDto.kt) | [`cancelHike.feature`](../src/test/resources/contracts/cancelHike.feature) | A05, A06, A08, A12 |

## Document-only use cases

UC03 Sign In, UC04 Sign Out and UC12 Generate Trail Usage Report are fully described in the report. Deliverable 1 explicitly excludes their use-case interfaces, so no application-command feature is required for them here. Identity and report assumptions are still documented.

## Shared types and boundaries

- `application.common`: trusted ActorContext/SystemContext and CommandResult/RejectionCode.
- `application.dtos.queries.InputTypes`: editable profile, emergency contact, waiver, certification and input enums.
- `application.dtos.results`: public browse and command result views; not command input DTOs.
- `domain`: hikes, registrations, hikers, trails, notifications, identity and reports, each with a README.

## Rubric coverage

| Item | Evidence |
|---|---|
| Cover / executive summary / teamwork / assumptions | Report sections 1-4; remaining team details explicitly blank |
| Context diagram / subdomains | Report sections 5-6; Mermaid diagram and seven package READMEs |
| All use-case analyses | Report section 7, UC01-UC12 |
| References | Report section 9 |
| Application commands / DTOs | Nine interfaces, eleven functions and eleven dedicated input DTOs plus shared inputs |
| Initial contracts | Eleven feature files, mapped above |
| Bonus | Report section 8, exactly five source-grounded ambiguity reviews |

