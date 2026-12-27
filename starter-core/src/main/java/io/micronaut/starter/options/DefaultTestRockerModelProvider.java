/*
 * Copyright 2017-2022 original authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.micronaut.starter.options;

import com.fizzed.rocker.RockerModel;
import org.jspecify.annotations.Nullable;

public class DefaultTestRockerModelProvider implements TestRockerModelProvider {
    private final RockerModel spock;
    private final RockerModel javaJunit;
    private final RockerModel groovyJunit;
    private final RockerModel kotlinJunit;
    private final RockerModel kotest;
    @Nullable
    private final RockerModel scalaJunit;

    public DefaultTestRockerModelProvider(RockerModel spock,
                                          RockerModel javaJunit,
                                          RockerModel groovyJunit,
                                          RockerModel kotlinJunit,
                                          RockerModel kotest) {
        this(spock, javaJunit, groovyJunit, kotlinJunit, kotest, null);
    }

    /**
     * @param spock The test for Spock
     * @param javaJunit The test for JUnit and Java
     * @param groovyJunit The test for JUnit and Groovy
     * @param kotlinJunit The test for JUnit and Kotlin
     * @param kotest The test for Kotest
     * @param scalaJunit The test for JUnit and Scala, or {@code null} if there is none
     * @since 5.3.0
     */
    public DefaultTestRockerModelProvider(RockerModel spock,
                                          RockerModel javaJunit,
                                          RockerModel groovyJunit,
                                          RockerModel kotlinJunit,
                                          RockerModel kotest,
                                          @Nullable RockerModel scalaJunit) {
        this.spock = spock;
        this.javaJunit = javaJunit;
        this.groovyJunit = groovyJunit;
        this.kotlinJunit = kotlinJunit;
        this.kotest = kotest;
        this.scalaJunit = scalaJunit;
    }

    @Override
    public RockerModel spock() {
        return spock;
    }

    @Override
    public RockerModel koTest() {
        return kotest;
    }

    @Override
    public RockerModel javaJunit() {
        return javaJunit;
    }

    @Override
    public RockerModel groovyJunit() {
        return groovyJunit;
    }

    @Override
    public RockerModel kotlinJunit() {
        return kotlinJunit;
    }

    @Override
    public RockerModel scalaJunit() {
        return scalaJunit != null ? scalaJunit : TestRockerModelProvider.super.scalaJunit();
    }
}
