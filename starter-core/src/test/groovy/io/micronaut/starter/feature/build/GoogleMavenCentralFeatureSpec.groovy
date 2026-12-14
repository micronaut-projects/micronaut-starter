package io.micronaut.starter.feature.build

import groovy.xml.XmlParser
import io.micronaut.starter.ApplicationContextSpec
import io.micronaut.starter.BuildBuilder
import io.micronaut.starter.build.GoogleMavenCentral
import io.micronaut.starter.build.MavenCentral
import io.micronaut.starter.feature.Category
import io.micronaut.starter.options.BuildTool
import spock.lang.Subject

class GoogleMavenCentralFeatureSpec extends ApplicationContextSpec {

    private static final String GOOGLE_URL = new GoogleMavenCentral().url

    @Subject
    GoogleMavenCentralFeature feature = beanContext.getBean(GoogleMavenCentralFeature)

    void "google-maven-central is a visible Development Tools feature"() {
        expect:
        feature.name == 'google-maven-central'
        feature.visible
        feature.category == Category.DEV_TOOLS
    }

    void "with google-maven-central the #buildTool build uses the Google mirror instead of mavenCentral()"(BuildTool buildTool) {
        when:
        String template = new BuildBuilder(beanContext, buildTool)
                .features(['google-maven-central'])
                .render()

        then:
        template.contains(GOOGLE_URL)
        !template.contains('mavenCentral()')

        where:
        buildTool << BuildTool.valuesGradle()
    }

    void "without google-maven-central the #buildTool build uses mavenCentral()"(BuildTool buildTool) {
        when:
        String template = new BuildBuilder(beanContext, buildTool).render()

        then:
        template.contains('mavenCentral()')
        !template.contains(GOOGLE_URL)

        where:
        buildTool << BuildTool.valuesGradle()
    }

    void "with google-maven-central the Maven build uses the Google mirror instead of Maven Central"() {
        when:
        String template = new BuildBuilder(beanContext, BuildTool.MAVEN)
                .features(['google-maven-central'])
                .render()
        def repositories = new XmlParser().parseText(template).repositories.repository

        then:
        repositories.find { it.id.text() == 'google-maven-central' }.url.text() == GOOGLE_URL
        !repositories.find { it.id.text() == 'central' }
        !repositories.find { it.url.text() == MavenCentral.URL }
    }

    void "without google-maven-central the Maven build uses Maven Central"() {
        when:
        String template = new BuildBuilder(beanContext, BuildTool.MAVEN).render()
        def repositories = new XmlParser().parseText(template).repositories.repository

        then:
        repositories.find { it.id.text() == 'central' }.url.text() == MavenCentral.URL
        !repositories.find { it.id.text() == 'google-maven-central' }
    }
}
