package io.micronaut.starter.util

import spock.lang.Specification

class NameUtilsSpec extends Specification {

    void "test an empty name throws a useful exception"() {
        when:
        NameUtils.parse(null)

        then:
        def ex = thrown(IllegalArgumentException)
        ex.message == '"null" is not a valid app name'

        when:
        NameUtils.parse("")

        then:
        ex = thrown(IllegalArgumentException)
        ex.message == '"" is not a valid app name'
    }

    void "the package #packageName is #scalaPackageName in Scala"(String packageName, String scalaPackageName) {
        expect:
        NameUtils.toScalaPackageName(packageName) == scalaPackageName

        where:
        packageName              || scalaPackageName
        "example"                || "example"
        "com.example.micronaut"  || "com.example.micronaut"
        "com.example.match"      || "com.example.`match`"
        "type.objects.object.io" || "`type`.objects.`object`.io"
    }
}
