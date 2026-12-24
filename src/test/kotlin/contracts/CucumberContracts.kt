// SEG3102 Project. Haojian Wang, 300411829

package contracts

import io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME
import org.junit.platform.suite.api.ConfigurationParameter
import org.junit.platform.suite.api.IncludeEngines
import org.junit.platform.suite.api.SelectClasspathResource
import org.junit.platform.suite.api.Suite

/** Runs every feature in src/test/resources/contracts with the step definitions in this package. */
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("contracts")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "contracts")
class CucumberContracts
