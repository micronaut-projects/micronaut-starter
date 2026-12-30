package io.micronaut.starter.options

import io.micronaut.starter.util.NameUtils
import spock.lang.Specification

class BuildToolSpec extends Specification {

    void "valueGradle return Groovy and Kotlin DSL"() {
        expect:
        BuildTool.valuesGradle().stream().allMatch { it.isGradle() }
        [BuildTool.GRADLE, BuildTool.GRADLE_KOTLIN] =~ BuildTool.valuesGradle()
        !BuildTool.PYRONAUT.isGradle()
    }

    void "the jar with the dependencies of #buildTool is #path"(BuildTool buildTool, String path) {
        expect:
        buildTool.getShadeJarDirectoryPattern(NameUtils.parse("example.micronaut.foo")) == path

        where:
        buildTool        || path
        BuildTool.GRADLE || "build/libs/foo-*-all.jar"
        BuildTool.MAVEN  || "target/foo-*.jar"
        BuildTool.SBT    || "target/out/jvm/scala-*/foo/foo-*-all.jar"
        BuildTool.MILL   || "out/assembly.dest/out.jar"
    }
}
