package io.micronaut.starter.feature.micrometer

import io.micronaut.starter.ApplicationContextSpec
import io.micronaut.starter.BuildBuilder
import io.micronaut.starter.application.generator.GeneratorContext
import io.micronaut.starter.build.BuildTestUtil
import io.micronaut.starter.build.BuildTestVerifier
import io.micronaut.starter.build.dependencies.MicronautDependencyUtils
import io.micronaut.starter.build.dependencies.Scope
import io.micronaut.starter.feature.Features
import io.micronaut.starter.feature.database.r2dbc.DataR2dbc
import io.micronaut.starter.feature.database.r2dbc.R2dbc
import io.micronaut.starter.feature.function.oraclefunction.OracleCloudFeature
import io.micronaut.starter.fixture.CommandOutputFixture
import io.micronaut.starter.options.BuildTool
import io.micronaut.starter.options.Language
import spock.lang.Issue
import spock.lang.Unroll

class MicrometerSpec extends ApplicationContextSpec implements CommandOutputFixture  {

    @Unroll
    void 'test micrometer feature #micrometerFeature.name contributes dependencies for #buildTool'(MicrometerRegistryFeature micrometerFeature, BuildTool buildTool) {
        given:
        Language language = supportedLanguages(buildTool).first()
        String template = new BuildBuilder(beanContext, buildTool)
                .language(language)
                .features([micrometerFeature.name])
                .render()
        when:
        String groupId = micrometerFeature instanceof OracleCloudFeature ?
                MicronautDependencyUtils.GROUP_ID_IO_MICRONAUT_ORACLE_CLOUD : MicronautDependencyUtils.GROUP_ID_MICRONAUT_MICROMETER
        String artifactId = micrometerFeature instanceof OracleCloudFeature ?
                OracleCloud.ARTIFACT_ID_MICRONAUT_ORACLECLOUD_MICROMETER : "micronaut-micrometer-registry-" + micrometerFeature.getImplementationName()
        BuildTestVerifier verifier = BuildTestUtil.verifier(buildTool, language, template)

        then:
        verifier.hasDependency(groupId, artifactId, Scope.COMPILE)

        where:
        [micrometerFeature, buildTool] << [beanContext.getBeansOfType(MicrometerRegistryFeature), BuildTool.values()].combinations()
    }

    void 'test gradle micrometer feature oracle cloud #buildTool'(BuildTool buildTool) {
        given:
        var name = beanContext.getBean(OracleCloud).getName()
        Language language = supportedLanguages(buildTool).first()

        when:
        String template = new BuildBuilder(beanContext, buildTool)
                .language(language)
                .features([name])
                .render()
        BuildTestVerifier verifier = BuildTestUtil.verifier(buildTool, language, template)

        then:
        verifier.hasDependency('io.micronaut.oraclecloud', 'micronaut-oraclecloud-bmc-monitoring', Scope.COMPILE)

        where:
        buildTool << BuildTool.values()
    }

    void "test #buildTool micrometer multiple features"(BuildTool buildTool) {
        when:
        Language language = supportedLanguages(buildTool).first()
        String template = new BuildBuilder(beanContext, buildTool)
                .language(language)
                .features(["micrometer-atlas", "micrometer-influx"])
                .render()

        then:
        BuildTestVerifier verifier = BuildTestUtil.verifier(buildTool, language, template)
        verifier.hasDependency("io.micronaut.micrometer", "micronaut-micrometer-core", Scope.COMPILE)
        verifier.hasDependency("io.micronaut.micrometer", "micronaut-micrometer-registry-atlas", Scope.COMPILE)
        verifier.hasDependency("io.micronaut.micrometer", "micronaut-micrometer-registry-influx", Scope.COMPILE)
        template.count("micronaut-micrometer-core") == 1

        where:
        buildTool << BuildTool.values()
    }

    @Unroll('test micrometer configuration for feature=#featureName #configKey')
    void 'test micrometer configuration'(String featureName, String configKey) {
        when:
        GeneratorContext commandContext = buildGeneratorContext([featureName])

        then: 'the micrometer configuration is enabled for the feature'
        commandContext.configuration.get("micronaut.metrics.export.${configKey}.enabled".toString()) == true
        commandContext.configuration.get('micronaut.metrics.enabled') == true

        where:
        featureName | configKey
        'micrometer-azure-monitor' |  'azuremonitor'
        'micrometer-new-relic' |  'newrelic'
        'micrometer-appoptics' | 'appoptics'
        'micrometer-signalfx' | 'signalfx'
        'micrometer-dynatrace' | 'dynatrace'
        'micrometer-prometheus-pushgateway' | 'prometheus.pushgateway'
        'micrometer-influx' | 'influx'
        'micrometer-oracle-cloud' | 'oraclecloud'
        'micrometer-graphite' | 'graphite'
        'micrometer-kairos' | 'kairos'
        'micrometer-stackdriver' | 'stackdriver'
        'micrometer-ganglia' | 'ganglia'
        'micrometer-elastic' | 'elastic'
        'micrometer-prometheus' | 'prometheus'
        'micrometer-statsd' | 'statsd'
        'micrometer-atlas' | 'atlas'
        'micrometer-jmx' | 'jmx'
        'micrometer-cloudwatch' | 'cloudwatch'
        'micrometer-datadog' | 'datadog'
        'micrometer-wavefront' | 'wavefront'
        'micrometer-humio' | 'humio'
    }

    void 'test mandatory dependencies for micrometer features are added'() {
        when: 'a new feature context with one micrometer feature'
        Features features = getFeatures(["micrometer-appoptics"])

        then: 'the micrometer feature is added and also micrometer-core and management'
        features.containsAll(['micrometer-appoptics', 'micrometer', 'management'])
    }

    void 'test title conversion is done properly'() {
        when: 'a feature with one word'
        Atlas atlas = beanContext.getBean(Atlas)

        then: 'the title is correct'
        atlas.title == 'Micrometer Atlas'

        when: 'a feature with two words in the name'
        NewRelic newRelic = beanContext.getBean(NewRelic)

        then: 'the title is correct'
        newRelic.title == 'Micrometer New Relic'
    }

    void 'test gradle micrometer-annotation feature for #language and buildTool: #buildTool'(Language language, BuildTool buildTool) {
        when:
        String template = new BuildBuilder(beanContext, buildTool)
                .language(language)
                .features(['micrometer-annotation'])
                .render()
        BuildTestVerifier verifier = BuildTestUtil.verifier(buildTool, language, template)

        then:
        verifier.hasManagedDependency("io.micronaut.micrometer", "micronaut-micrometer-annotation", Scope.ANNOTATION_PROCESSOR, "micronaut.micrometer.version")

        where:
        [language, buildTool] << [Language.values(), BuildTool.values()].combinations().findAll { it -> supportedLanguages(it[1]).contains(it[0]) }
    }

    void 'test mandatory dependencies and configurations are added with micrometer-annotation'() {
        given:
        List<String> feature = ['micrometer-annotation']

        when:
        Features features = getFeatures(feature)
        GeneratorContext commandContext = buildGeneratorContext(feature)

        then:
        features.containsAll(['micrometer-annotation', 'micrometer', 'management'])

        and:
        commandContext.configuration.get('micronaut.metrics.enabled') == true
    }

    void "test micrometer annotation and feature for buildTool=#buildTool"(BuildTool buildTool) {
        when:
        Language language = supportedLanguages(buildTool).first()
        String template = new BuildBuilder(beanContext, buildTool)
                .language(language)
                .features(["micrometer-atlas", "micrometer-annotation"])
                .render()
        def deps = template.readLines().grep(~/.*io\.micronaut\.micrometer.*/).collect{ it.trim() }
        BuildTestVerifier verifier = BuildTestUtil.verifier(buildTool, language, template)

        then:
        deps.size() == 3
        verifier.hasDependency("io.micronaut.micrometer", "micronaut-micrometer-core", Scope.COMPILE)
        verifier.hasDependency("io.micronaut.micrometer", "micronaut-micrometer-registry-atlas", Scope.COMPILE)
        verifier.hasDependency("io.micronaut.micrometer", "micronaut-micrometer-annotation", Scope.ANNOTATION_PROCESSOR)

        where:
        buildTool << BuildTool.values()
    }

    void "test micrometer dependencies for micrometer-atlas and micrometer-annotation for buildTool=#buildTool"(BuildTool buildTool) {
        when:
        Language language = supportedLanguages(buildTool).first()
        String template = new BuildBuilder(beanContext, buildTool)
                .language(language)
                .features(["micrometer-atlas", "micrometer-annotation"])
                .render()
        def deps = template.readLines().grep(~/.*io\.micronaut\.micrometer.*/).collect{ it.trim() }
        BuildTestVerifier verifier = BuildTestUtil.verifier(buildTool, language, template)

        then:
        deps.size() == 3
        verifier.hasDependency("io.micronaut.micrometer", "micronaut-micrometer-core", Scope.COMPILE)
        verifier.hasDependency("io.micronaut.micrometer", "micronaut-micrometer-registry-atlas", Scope.COMPILE)
        verifier.hasDependency("io.micronaut.micrometer", "micronaut-micrometer-annotation", Scope.ANNOTATION_PROCESSOR)

        where:
        buildTool << BuildTool.values()
    }

    @Issue("https://github.com/micronaut-projects/micronaut-starter/issues/1535")
    void "test #micrometerFeature includes r2dbc-pool runtime when combined with #r2dbcFeature "(
            Language language, BuildTool buildTool, String r2dbcFeature, String micrometerFeature
    ) {
        when:
        String template = new BuildBuilder(beanContext, buildTool)
                .language(language)
                .features([r2dbcFeature, micrometerFeature])
                .render()

        BuildTestVerifier verifier = BuildTestUtil.verifier(buildTool, language, template)

        then:
        verifier.hasDependency("io.r2dbc", "r2dbc-pool", Scope.RUNTIME)

        where:
        [language, buildTool, r2dbcFeature, micrometerFeature] << [
                Language.values(),
                BuildTool.values(),
                [R2dbc.NAME, DataR2dbc.NAME],
                beanContext.getBeansOfType(MicrometerFeature)*.name.toList()
        ].combinations().findAll { it -> supportedLanguages(it[1]).contains(it[0]) }
    }

    @Issue("https://github.com/micronaut-projects/micronaut-starter/issues/1535")
    void "test #micrometerFeature without r2dbc feature does not includes r2dbc-pool runtime"(
            Language language, BuildTool buildTool, String micrometerFeature
    ) {
        when:
        String template = new BuildBuilder(beanContext, buildTool)
                .language(language)
                .features([micrometerFeature])
                .render()

        BuildTestVerifier verifier = BuildTestUtil.verifier(buildTool, language, template)

        then:
        !verifier.hasDependency("io.r2dbc", "r2dbc-pool", Scope.RUNTIME)

        where:
        [language, buildTool, micrometerFeature] << [
                Language.values(),
                BuildTool.values(),
                beanContext.getBeansOfType(MicrometerFeature)*.name.toList()
        ].combinations().findAll { it -> supportedLanguages(it[1]).contains(it[0]) }
    }
}
