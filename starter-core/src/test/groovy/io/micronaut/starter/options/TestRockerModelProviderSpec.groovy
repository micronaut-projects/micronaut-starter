package io.micronaut.starter.options

import com.fizzed.rocker.RockerModel
import io.micronaut.starter.util.LanguageUtils
import spock.lang.Specification
import spock.lang.Unroll

class TestRockerModelProviderSpec extends Specification {

    @Unroll
    void "a delegate method is defined for language: #language and test framework: #testFramework "(Language language,
                                                                                                    TestFramework testFramework) {
        given:
        TestRockerModelProvider provider = new TestRockerModelProvider() {

            @Override
            RockerModel spock() {
                return null
            }
            
            @Override
            RockerModel koTest() {
                return null
            }

            @Override
            RockerModel javaJunit() {
                return null
            }

            @Override
            RockerModel groovyJunit() {
                return null
            }

            @Override
            RockerModel kotlinJunit() {
                return null
            }

            @Override
            RockerModel scalaJunit() {
                return null
            }
        }

        when:
        provider.findModel(language, testFramework)

        then:
        noExceptionThrown()

        where:
        [language, testFramework] << [
                LanguageUtils.JVM_LANGUAGES,
                TestFrameworkUtils.JVM_TEST_FRAMEWORKS
        ].combinations()
    }
}
