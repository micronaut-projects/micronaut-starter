package io.micronaut.starter.feature.function.awslambda

import io.micronaut.starter.ApplicationContextSpec
import io.micronaut.starter.BuildBuilder
import io.micronaut.starter.application.ApplicationType
import io.micronaut.starter.build.BuildTestUtil
import io.micronaut.starter.build.BuildTestVerifier
import io.micronaut.starter.build.dependencies.Scope
import io.micronaut.starter.feature.MicronautRuntimeFeature
import io.micronaut.starter.feature.aws.AwsLambdaFeatureValidator
import io.micronaut.starter.feature.graalvm.GraalVMFeatureValidator
import io.micronaut.starter.fixture.CommandOutputFixture
import io.micronaut.starter.options.BuildTool
import io.micronaut.starter.options.BuildToolUtils
import io.micronaut.starter.options.Language
import io.micronaut.starter.options.MicronautJdkVersionConfiguration
import io.micronaut.starter.options.Options
import io.micronaut.starter.options.TestFramework
import io.micronaut.starter.util.LanguageUtils
import io.micronaut.starter.util.VersionInfo
import spock.lang.Shared
import spock.lang.Subject

class AwsLambdaSpec extends ApplicationContextSpec implements CommandOutputFixture {

    @Shared
    @Subject
    AwsLambda awsLambda = beanContext.getBean(AwsLambda)

    @Shared
    Options options = new Options(Language.JAVA, TestFramework.JUNIT, BuildTool.GRADLE, AwsLambdaFeatureValidator.firstSupportedJdk())

    void 'test gradle.properties does not contain micronaut.runtime'(ApplicationType applicationType) {
        when:
        Map<String, String> output = generate(applicationType, options, [AwsLambda.FEATURE_NAME_AWS_LAMBDA])
        String properties = output["gradle.properties"]

        then:
        properties
        !properties.contains(MicronautRuntimeFeature.PROPERTY_MICRONAUT_RUNTIME)
        output["build.gradle"].contains('runtime("lambda_java")')

        where:
        applicationType << [ApplicationType.DEFAULT, ApplicationType.FUNCTION]
    }

    void 'test readme.md with feature aws-lambda contains links to micronaut docs'(ApplicationType applicationType) {
        when:
        Map<String, String> output = generate(applicationType, options, [AwsLambda.FEATURE_NAME_AWS_LAMBDA])
        String readme = output["README.md"]

        then:
        readme
        readme.contains("https://micronaut-projects.github.io/micronaut-aws/latest/guide/index.html#lambda")

        where:
        applicationType << [ApplicationType.DEFAULT, ApplicationType.FUNCTION]
    }

    void 'test readme.md for application #applicationType feature aws-lambda contains Handler '(ApplicationType applicationType,
                                                                                                String handler) {
        when:
        Map<String, String> output = generate(applicationType, options, [AwsLambda.FEATURE_NAME_AWS_LAMBDA])
        String readme = output["README.md"]

        then:
        readme
        readme.contains("[AWS Lambda Handler](https://docs.aws.amazon.com/lambda/latest/dg/java-handler.html)")
        readme.contains("Handler: $handler".toString())

        where:
        applicationType             | handler
        ApplicationType.DEFAULT     | 'io.micronaut.function.aws.proxy.payload1.ApiGatewayProxyRequestEventFunction'
        ApplicationType.FUNCTION    | 'example.micronaut.FunctionRequestHandler'
    }

    void "aws-lambda does not support #description"(ApplicationType applicationType, String description) {
        expect:
        !awsLambda.supports(applicationType)

        where:
        applicationType << ApplicationType.values().toList() -  [ApplicationType.DEFAULT, ApplicationType.FUNCTION]
        description = applicationType.name
    }

    void "aws-lambda supports function application type"(ApplicationType applicationType) {
        expect:
        awsLambda.supports(applicationType)

        where:
        applicationType << [ApplicationType.DEFAULT, ApplicationType.FUNCTION]
    }

    void 'aws-lambda is the default feature for function for gradle and language=#language'(Language language) {
        when:
        String template = new BuildBuilder(beanContext, BuildTool.GRADLE)
                .language(language)
                .applicationType(ApplicationType.FUNCTION)
                .render()

        then:
        template.contains('implementation("io.micronaut.aws:micronaut-function-aws")')

        where:
        language << LanguageUtils.JVM_LANGUAGES
    }

    void "'aws-lambda feature is default feature for function  and #language and #buildTool"(Language language, BuildTool buildTool) {
        when:
        BuildTestVerifier verifier = verifier(buildTool, language, [])

        then:
        !verifier.hasDependency('io.micronaut', 'micronaut-http-server-netty')
        verifier.hasDependency('io.micronaut.aws', 'micronaut-function-aws')
        verifier.hasDependency('io.micronaut.crac', 'micronaut-crac')
        verifier.hasDependency('com.amazonaws', 'aws-lambda-java-events')

        where:
        [language, buildTool] << [Language.values(), BuildToolUtils.JVM_BUILD_TOOLS].combinations().findAll { it -> supportedLanguages(it[1]).contains(it[0]) }
    }

    void "aws-lambda dependencies for aws-lambda function and #language and #buildTool"(Language language, BuildTool buildTool) {
        when:
        BuildTestVerifier verifier = verifier(buildTool, language, [AwsLambda.FEATURE_NAME_AWS_LAMBDA])

        then:
        !verifier.hasDependency('io.micronaut', 'micronaut-http-server-netty')
        verifier.hasDependency('io.micronaut.aws', 'micronaut-function-aws')

        where:
        [language, buildTool] << [Language.values(), BuildToolUtils.JVM_BUILD_TOOLS].combinations().findAll { it -> supportedLanguages(it[1]).contains(it[0]) }
    }

    void "aws-lambda adds micronaut-aws-lambda-events-serde since serde-jackson is the default json feature for #language and #buildTool"(Language language, BuildTool buildTool) {
        when:
        BuildTestVerifier verifier = verifier(buildTool, language, [AwsLambda.FEATURE_NAME_AWS_LAMBDA], ApplicationType.DEFAULT)

        then:
        verifier.hasDependency("io.micronaut.aws", "micronaut-aws-lambda-events-serde", Scope.COMPILE)

        where:
        [language, buildTool] << [Language.values(), BuildToolUtils.JVM_BUILD_TOOLS].combinations().findAll { it -> supportedLanguages(it[1]).contains(it[0]) }
    }

    void "aws-lambda does not add micronaut-aws-lambda-events-serde when jackson-databind feature is added for #language and #buildTool"(Language language, BuildTool buildTool) {
        when:
        BuildTestVerifier verifier = verifier(buildTool, language, [AwsLambda.FEATURE_NAME_AWS_LAMBDA, 'jackson-databind'], ApplicationType.DEFAULT)

        then:
        !verifier.hasDependency("io.micronaut.aws", "micronaut-aws-lambda-events-serde", Scope.COMPILE)

        where:
        [language, buildTool] << [Language.values(), BuildToolUtils.JVM_BUILD_TOOLS].combinations().findAll { it -> supportedLanguages(it[1]).contains(it[0]) }
    }

    private BuildTestVerifier verifier(BuildTool buildTool,
                            Language language,
                            List<String> features,
                            ApplicationType applicationType = ApplicationType.FUNCTION) {
        String template = template(buildTool, language, features, applicationType)
        BuildTestUtil.verifier(buildTool, template)
    }

    private String template(BuildTool buildTool,
                            Language language,
                            List<String> features,
                            ApplicationType applicationType = ApplicationType.FUNCTION) {
        new BuildBuilder(beanContext, buildTool)
                .features(features)
                .language(language)
                .applicationType(applicationType)
                .render()
    }

    void 'aws-lambda feature is default feature for function and language=#language'(Language language) {
        when:
        String template = template(BuildTool.MAVEN, language, [])

        then:
        template.contains('''\
      <plugin>
        <groupId>io.micronaut.maven</groupId>
        <artifactId>micronaut-maven-plugin</artifactId>
''')

        where:
        language << supportedLanguages(BuildTool.MAVEN)
    }

    void 'function with gradle and feature aws-lambda for language=#language'() {
        when:
        String build = template(BuildTool.GRADLE, language, [AwsLambda.FEATURE_NAME_AWS_LAMBDA])

        then:
        build.contains('runtime("lambda_java")')

        where:
        language << LanguageUtils.JVM_LANGUAGES
    }

    void "aws-lambda dependencies for aws-lambda, graalvm function and #language and #buildTool"(Language language, BuildTool buildTool) {
        when:
        BuildTestVerifier verifier = verifier(buildTool, language, [AwsLambda.FEATURE_NAME_AWS_LAMBDA, 'graalvm'])

        then:
        !verifier.hasDependency('io.micronaut', 'micronaut-http-server-netty')
        verifier.hasDependency('io.micronaut.aws', 'micronaut-function-aws')

        where:
        [language, buildTool] << [GraalVMFeatureValidator.supportedLanguages(), BuildTool.values().findAll { BuildToolUtils.hasMicronautPlugin(it) }].combinations().findAll { it -> supportedLanguages(it[1]).contains(it[0]) }
    }

    void 'function with gradle, with features aws-lambda and graalvm for language=#language'() {
        when:
        String build = template(BuildTool.GRADLE, language, [AwsLambda.FEATURE_NAME_AWS_LAMBDA, 'graalvm'])

        then:
        build.contains('runtime("lambda_provided")')

        where:
        // Graalvm feature doesn't work with Groovy
        language << GraalVMFeatureValidator.supportedLanguages()
    }

    void 'files with gradle and feature aws-lambda for language=#language'() {
        when:
        Map<String, String> output = generate(
                ApplicationType.FUNCTION,
                createOptions(language),
                [AwsLambda.FEATURE_NAME_AWS_LAMBDA]
        )

        then:
        output.containsKey("$srcDir/example/micronaut/FunctionRequestHandler.$extension".toString())
        output.containsKey(language.getDefaults().getTest().getSourcePath("/example/micronaut/FunctionRequestHandler", language))

        where:
        language << LanguageUtils.JVM_LANGUAGES
        extension << LanguageUtils.JVM_LANGUAGES*.extension
        srcDir << LanguageUtils.JVM_LANGUAGES*.srcDir
        testSrcDir << LanguageUtils.JVM_LANGUAGES*.testSrcDir
    }

    void 'function with maven and feature aws-lambda for language=#language'(
            Language language, String extension, String srcDir, String testSrcDir) {
        when:
        Map<String, String> output = generate(
                ApplicationType.FUNCTION,
                createOptions(language, BuildTool.MAVEN),
                [AwsLambda.FEATURE_NAME_AWS_LAMBDA]
        )
        String build = output['pom.xml']

        then:
        build.contains('<artifactId>micronaut-function-aws</artifactId>')
        !build.contains('<exec.mainClass>')
        !build.contains('</exec.mainClass>')
        !build.contains('<artifactId>micronaut-http-server-netty</artifactId>')

        output.containsKey("$srcDir/example/micronaut/FunctionRequestHandler.$extension".toString())
        output.containsKey(language.getDefaults().getTest().getSourcePath("/example/micronaut/FunctionRequestHandler", language))

        where:
        [language, extension, srcDir, testSrcDir] << supportedLanguages(BuildTool.MAVEN).collect {
            [it, it.extension, it.srcDir, it.testSrcDir]
        }
    }

    void 'Application file is generated for a default application type with gradle and features aws-lambda and graalvm for language: #language'(ApplicationType applicationType, Language language, BuildTool buildTool) {
        given:
        String extension = language.extension
        Options options = createOptions(language, buildTool)
        when:
        Map<String, String> output = generate(
                applicationType,
                options,
                [AwsLambda.FEATURE_NAME_AWS_LAMBDA, 'graalvm']
        )

        then:
        if (applicationType == ApplicationType.DEFAULT) {
            assert output.containsKey("${language.srcDir}/example/micronaut/Application.${extension}".toString())
        }

        when:
        String fileName = buildTool.getBuildFileName()
        String buildGradle = output[fileName]
        String javaVersion = options.javaVersion.majorVersion()

        then:
        !buildGradle.contains('id "application"')
        if (applicationType == ApplicationType.DEFAULT) {
            assert buildGradle.contains('mainClass = ')
        }
        buildGradle.contains('id("io.micronaut.application")')

        if (buildTool == BuildTool.GRADLE_KOTLIN) {
            String expected = '''
tasks.named<io.micronaut.gradle.docker.NativeImageDockerfile>("dockerfileNative") {
    jdkVersion = "''' + javaVersion +'''"
    args(
        "-XX:MaximumHeapSizePercent=80",
        "-Dio.netty.allocator.numDirectArenas=0",
        "-Dio.netty.noPreferDirect=true"
    )
}'''
            assert buildGradle.contains(expected)
        } else if (buildTool == BuildTool.GRADLE) {
            String expected = '''
tasks.named("dockerfileNative") {
    jdkVersion = "''' + javaVersion + '''"
    args(
        "-XX:MaximumHeapSizePercent=80",
        "-Dio.netty.allocator.numDirectArenas=0",
        "-Dio.netty.noPreferDirect=true"
    )
}'''
            assert buildGradle.contains(expected)
        }

        where:
        [applicationType, language, buildTool] << [
                [ApplicationType.DEFAULT, ApplicationType.FUNCTION],
                [Language.JAVA, Language.KOTLIN],
                [BuildTool.GRADLE, BuildTool.GRADLE_KOTLIN]
        ].combinations()
    }

    void "kotlin.ksp plugin is applied before micronaut library plugin"() {
        when:
        Map<String, String> output = generate(
                ApplicationType.FUNCTION,
                createOptions(Language.KOTLIN, BuildTool.GRADLE_KOTLIN),
                [AwsLambda.FEATURE_NAME_AWS_LAMBDA]
        )
        String buildGradle = output['build.gradle.kts']

        then:
        buildGradle.contains('com.google.devtools.ksp')
        buildGradle.contains('io.micronaut.library')
        buildGradle.indexOf('com.google.devtools.ksp') < buildGradle.indexOf('io.micronaut.library')
    }

    void 'Application file is generated for a default application type with gradle Kotlin DSL and features aws-lambda for language: #language'(Language language, String extension) {
        given:
        BuildTool buildTool = BuildTool.GRADLE_KOTLIN
        when:
        Options options = createOptions(language, buildTool)
        Map<String, String> output = generate(
                ApplicationType.DEFAULT,
                options,
                [AwsLambda.FEATURE_NAME_AWS_LAMBDA]
        )

        then:
        output.containsKey("${language.srcDir}/example/micronaut/Application.${extension}".toString())

        when:
        String buildGradle = output[buildTool.buildFileName]
        String javaVersion = options.javaVersion.majorVersion()

        then:
        !buildGradle.contains('id "application"')
        buildGradle.contains('mainClass = ')
        buildGradle.contains('id("io.micronaut.application")')
        buildGradle.contains('''
tasks.named<io.micronaut.gradle.docker.NativeImageDockerfile>("dockerfileNative") {
    jdkVersion = "''' + javaVersion + '''"
    args(
        "-XX:MaximumHeapSizePercent=80",
        "-Dio.netty.allocator.numDirectArenas=0",
        "-Dio.netty.noPreferDirect=true"
    )
}''')
        where:
        language << LanguageUtils.JVM_LANGUAGES
        extension << LanguageUtils.JVM_LANGUAGES*.extension
    }

    void 'Application file is generated for a default application type with gradle and features aws-lambda and graalvm for language: #language'(Language language, String extension) {
        when:
        def output = generate(
                ApplicationType.DEFAULT,
                new Options(language, TestFramework.JUNIT, BuildTool.GRADLE, MicronautJdkVersionConfiguration.DEFAULT_OPTION),
                [AwsLambda.FEATURE_NAME_AWS_LAMBDA, 'graalvm']
        )

        then:
        output.containsKey("${language.srcDir}/example/micronaut/Application.${extension}".toString())

        where:
        language << GraalVMFeatureValidator.supportedLanguages()
        extension << GraalVMFeatureValidator.supportedLanguages()*.extension
    }

    void 'Application file is generated for a default application type with gradle and features aws-lambda and aws-lambda-custom-runtime for language: #language'(Language language, String extension) {
        when:
        def output = generate(
                ApplicationType.DEFAULT,
                new Options(language, TestFramework.JUNIT, BuildTool.GRADLE, MicronautJdkVersionConfiguration.DEFAULT_OPTION),
                [AwsLambda.FEATURE_NAME_AWS_LAMBDA, 'aws-lambda-custom-runtime']
        )

        then:
        !output.containsKey("${language.srcDir}/example/micronaut/Application.${extension}".toString())

        when:
        def buildGradle = output['build.gradle']

        then:
        buildGradle.contains('mainClass = "io.micronaut.function.aws.runtime.MicronautLambdaRuntime"')

        where:
        language << LanguageUtils.JVM_LANGUAGES
        extension << LanguageUtils.JVM_LANGUAGES*.extension
    }

    void 'aws-lambda features includes dependency to micronaut-function-aws-api-proxy for function for gradle and language=#language'(Language language) {
        when:
        String template = new BuildBuilder(beanContext, BuildTool.GRADLE)
                .features([AwsLambda.FEATURE_NAME_AWS_LAMBDA])
                .language(language)
                .render()

        then:
        template.contains('runtime("lambda_java")')
        !template.contains('implementation("io.micronaut:micronaut-http-server-netty")')
        !template.contains('implementation("io.micronaut:micronaut-http-client-jdk")')

        where:
        language << LanguageUtils.JVM_LANGUAGES
    }

    void 'aws-lambda features includes dependency to micronaut-function-aws-api-proxy for function for gradle and language=#language with graalvm'(Language language) {
        when:
        String template = new BuildBuilder(beanContext, BuildTool.GRADLE)
                .features([AwsLambda.FEATURE_NAME_AWS_LAMBDA, 'graalvm'])
                .language(language)
                .render()

        then:
        template.contains('runtime("lambda_provided")')
        !template.contains('implementation("io.micronaut:micronaut-http-server-netty")')
        template.contains('implementation("io.micronaut:micronaut-http-client-jdk")')

        where:
        language << GraalVMFeatureValidator.supportedLanguages()
    }

    void 'test maven micronaut-function-aws-api-proxy feature for language=#language'(Language language) {
        when:
        String template = new BuildBuilder(beanContext, BuildTool.MAVEN)
                .language(language)
                .features([AwsLambda.FEATURE_NAME_AWS_LAMBDA])
                .render()
        BuildTestVerifier verifier = BuildTestUtil.verifier(BuildTool.MAVEN, language, template)

        then:
        verifier.hasDependency("io.micronaut.aws", "micronaut-function-aws-api-proxy", Scope.COMPILE)

        where:
        language << supportedLanguages(BuildTool.MAVEN)
    }

    void 'the archive that #buildTool deploys does not have the proxy test library'(BuildTool buildTool) {
        when:
        String template = new BuildBuilder(beanContext, buildTool)
                .language(Language.SCALA)
                .features([AwsLambda.FEATURE_NAME_AWS_LAMBDA])
                .render()
        BuildTestVerifier verifier = BuildTestUtil.verifier(buildTool, Language.SCALA, template)

        then:
        verifier.hasDependency("io.micronaut.aws", "micronaut-function-aws-api-proxy", Scope.COMPILE)
        verifier.hasDependency("io.micronaut.aws", "micronaut-function-aws-api-proxy-test", Scope.TEST)
        !verifier.hasDependency("io.micronaut.aws", "micronaut-function-aws-api-proxy-test", Scope.COMPILE)

        where:
        buildTool << [BuildTool.SBT, BuildTool.MILL]
    }

    void '#applicationType app with gradle and feature aws-lambda and graalvm applies aws-lambda-custom-runtime for language=#language'(
            ApplicationType applicationType,
            Language language
    ) {
        when:
        def output = generate(
                applicationType,
                new Options(language, TestFramework.JUNIT, BuildTool.GRADLE, MicronautJdkVersionConfiguration.DEFAULT_OPTION),
                [AwsLambda.FEATURE_NAME_AWS_LAMBDA, 'graalvm']
        )
        String build = output['build.gradle']

        BuildTestVerifier verifier = BuildTestUtil.verifier(BuildTool.GRADLE, build)

        then:
        build.contains('runtime("lambda_provided")')
        verifier.hasDependency("io.micronaut.aws", "micronaut-function-aws-custom-runtime", Scope.COMPILE) == (applicationType == ApplicationType.FUNCTION)
        !verifier.hasDependency("io.micronaut", "micronaut-http-server-netty", Scope.COMPILE)

        // Specifically added in io.micronaut.starter.feature.other.HttpClientTest.apply
        verifier.hasDependency("io.micronaut", "micronaut-http-client-jdk")

        where:
        [applicationType, language] << [
                [ApplicationType.DEFAULT, ApplicationType.FUNCTION],
                GraalVMFeatureValidator.supportedLanguages()
        ].combinations()
    }

    void 'app with maven and feature aws-lambda does not apply aws-lambda-custom-runtime for language=#language'() {
        when:
        def output = generate(
                ApplicationType.DEFAULT,
                createOptions(language, BuildTool.MAVEN),
                [AwsLambda.FEATURE_NAME_AWS_LAMBDA]
        )
        String build = output['pom.xml']
        BuildTestVerifier verifier = BuildTestUtil.verifier(BuildTool.MAVEN, build)

        then:
        build.contains('<exec.mainClass>')
        build.contains('</exec.mainClass>')

        !verifier.hasDependency("io.micronaut.aws", "micronaut-function-aws-custom-runtime")
        !verifier.hasDependency("io.micronaut", "micronaut-http-server-netty", Scope.COMPILE)
        verifier.hasDependency('io.micronaut.aws', 'micronaut-function-aws-api-proxy', Scope.COMPILE)
        verifier.hasDependency("io.micronaut", "micronaut-http-client-jdk", Scope.TEST)
        !verifier.hasDependency("io.micronaut", "micronaut-http-client-jdk", Scope.COMPILE)

        where:
        language << supportedLanguages(BuildTool.MAVEN)
    }

    void 'app with maven and feature aws-lambda and graalvm applies aws-lambda-custom-runtime for language=#language'() {
        when:
        def output = generate(
                ApplicationType.DEFAULT,
                new Options(language, TestFramework.JUNIT, BuildTool.MAVEN, MicronautJdkVersionConfiguration.DEFAULT_OPTION),
                [AwsLambda.FEATURE_NAME_AWS_LAMBDA, 'graalvm']
        )
        String build = output['pom.xml']
        BuildTestVerifier verifier = BuildTestUtil.verifier(BuildTool.MAVEN, build)

        then:
        build.contains('<exec.mainClass>io.micronaut.function.aws.runtime.MicronautLambdaRuntime</exec.mainClass>')

        verifier.hasDependency('io.micronaut.aws', 'micronaut-function-aws-api-proxy', Scope.COMPILE)
        verifier.hasDependency("io.micronaut.aws", "micronaut-function-aws-custom-runtime", Scope.COMPILE)
        !verifier.hasDependency("io.micronaut", "micronaut-http-server-netty", Scope.COMPILE)

        // Specifically added in io.micronaut.starter.feature.other.HttpClientTest.apply
        verifier.hasDependency("io.micronaut", "micronaut-http-client-jdk")

        where:
        language << [Language.JAVA]
    }

    void 'app with gradle and feature aws-lambda for language=#language'() {
        when:
        Map<String, String> output = generate(
                ApplicationType.DEFAULT,
                createOptions(language),
                [AwsLambda.FEATURE_NAME_AWS_LAMBDA]
        )
        String build = output['build.gradle.kts']

        then:
        build.contains('runtime("lambda_java")')
        !build.contains('implementation("io.micronaut:micronaut-http-server-netty")')
        !build.contains('implementation("io.micronaut:micronaut-http-client-jdk")')

        output.containsKey("$srcDir/example/micronaut/HomeController.$extension".toString())
        output.containsKey(language.getDefaults().getTest().getSourcePath("/example/micronaut/HomeController", language))

        where:
        language << LanguageUtils.JVM_LANGUAGES
        extension << LanguageUtils.JVM_LANGUAGES*.extension
        srcDir << LanguageUtils.JVM_LANGUAGES*.srcDir
        testSrcDir << LanguageUtils.JVM_LANGUAGES*.testSrcDir
    }

    void 'app with maven and feature aws-lambda for language=#language'() {
        when:
        Map<String, String> output = generate(
                ApplicationType.DEFAULT,
                createOptions(language, BuildTool.MAVEN),
                [AwsLambda.FEATURE_NAME_AWS_LAMBDA]
        )
        String build = output['pom.xml']

        then:
        build.contains('<artifactId>micronaut-function-aws-api-proxy</artifactId>')
        !build.contains('<artifactId>micronaut-http-server-netty</artifactId>')
        output.containsKey("$srcDir/example/micronaut/HomeController.$extension".toString())
        output.containsKey(language.getDefaults().getTest().getSourcePath("/example/micronaut/HomeController", language))

        where:
        [language, extension, srcDir, testSrcDir] << supportedLanguages(BuildTool.MAVEN).collect {
            [it, it.extension, it.srcDir, it.testSrcDir]
        }
    }

    private static Options createOptions(Language language, BuildTool buildTool = BuildTool.DEFAULT_OPTION) {
        new Options(language, language.getDefaults().getTest(), buildTool, AwsLambdaFeatureValidator.firstSupportedJdk())
    }
}
