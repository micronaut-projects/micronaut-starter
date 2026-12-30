/*
 * Copyright 2017-2026 original authors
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
package io.micronaut.starter.feature.build.mill

import spock.lang.Requires
import spock.lang.Specification
import spock.lang.TempDir

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermission
import java.util.stream.Stream

/**
 * The scripts are the ones of Mill, with a few changes that have to be made again when they are updated.
 */
class MillScriptSpec extends Specification {

    private static final String OUTPUT_ARGUMENT = 'while [ "$1" != "-o" ]; do shift; done; file="$2"'

    @TempDir
    Path dir

    void 'the #script script falls back to the Mill version of the build'(String script, String assignment) {
        expect:
        getClass().getResource("/mill/$script").text.contains(assignment)

        where:
        script     || assignment
        "mill"     || "then DEFAULT_MILL_VERSION=\"$Mill.MILL_VERSION\"; fi\n"
        "mill.bat" || "set \"DEFAULT_MILL_VERSION=$Mill.MILL_VERSION\" )"
    }

    @Requires({ os.linux || os.macOs })
    void 'the mill script downloads #artifact on Linux with the architecture #architecture'(String architecture, String artifact) {
        given: 'a system with that architecture'
        Path commands = Files.createDirectory(dir.resolve("commands"))
        command(commands, "uname", "case \"\$1\" in -m) echo $architecture ;; *) echo Linux ;; esac")
        command(commands, "ldd", "echo 'ldd (GNU libc) 2.43'")

        when:
        Process process = run(millScript(), commands, [MILL_TEST_DRY_RUN_LAUNCHER_SCRIPT: "1"])
        List<String> output = process.inputStream.readLines()

        then:
        process.waitFor() == 0
        output[0] == "https://repo1.maven.org/maven2/com/lihaoyi/$artifact/$Mill.MILL_VERSION/$artifact-${Mill.MILL_VERSION}.exe"

        where:
        architecture || artifact
        "x86_64"     || "mill-dist-native-linux-amd64"
        "aarch64"    || "mill-dist-native-linux-aarch64"
        "s390x"      || "mill-dist"
        "riscv64"    || "mill-dist"
    }

    @Requires({ os.linux || os.macOs })
    void 'two runs of the mill script can download at the same time'() {
        given: 'a download that takes a moment, in two parts'
        Path commands = Files.createDirectory(dir.resolve("commands"))
        command(commands, "curl", """\
$OUTPUT_ARGUMENT
echo '#!/bin/sh' > "\$file"
touch "$dir/started.\$\$"
while [ "\$(ls "$dir" | grep -c started)" -lt 2 ]; do sleep 0.1; done
[ -f "$dir/first" ] && sleep 1 || touch "$dir/first"
echo 'echo complete' >> "\$file\"""")

        when:
        Path script = millScript()
        List<Process> processes = (1..2).collect { run(script, commands) }
        List<String> outputs = processes.collect { it.inputStream.text }

        then:
        processes*.waitFor() == [0, 0]
        outputs.every { it.endsWith("complete\n") }

        and: 'only the launcher is left, and others can run it'
        List<Path> files = downloads()
        files.size() == 1
        Files.readString(files[0]) == "#!/bin/sh\necho complete\n"
        Files.getPosixFilePermissions(files[0]).containsAll([PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_EXECUTE])
        !Files.exists(dir.resolve("out"))
    }

    @Requires({ os.linux || os.macOs })
    void 'the mill script keeps nothing of a download that fails'() {
        given:
        Path commands = Files.createDirectory(dir.resolve("commands"))
        command(commands, "curl", """\
$OUTPUT_ARGUMENT
echo '#!/bin/sh' > "\$file"
exit 22""")

        when:
        Process process = run(millScript(), commands)
        process.inputStream.text

        then:
        process.waitFor() == 22
        downloads().empty
    }

    void 'the mill.bat script stops if the download fails'() {
        given:
        String script = getClass().getResource("/mill/mill.bat").text.readLines()*.trim().findAll { !it.startsWith("rem ") }.join("\n")
        int download = script.indexOf("\ncurl ")
        int move = script.indexOf("\nmove /y ")

        expect:
        0 < download && download < move
        script.substring(download, move).contains('''
if errorlevel 1 (
if exist "!MILL_TEMP_DOWNLOAD_FILE!" del "!MILL_TEMP_DOWNLOAD_FILE!"
exit /b 1
)
''')
    }

    private Path millScript() {
        Files.writeString(dir.resolve("mill"), getClass().getResource("/mill/mill").text)
    }

    private Process run(Path script, Path commands, Map<String, String> environment = [:]) {
        ProcessBuilder builder = new ProcessBuilder("sh", script.toString()).directory(dir.toFile()).redirectErrorStream(true)
        builder.environment().keySet().removeIf { it.startsWith("MILL_") || it == "DEFAULT_MILL_VERSION" }
        builder.environment() << [PATH: "$commands:${System.getenv("PATH")}".toString(), XDG_CACHE_HOME: dir.resolve("cache").toString()] + environment
        builder.start()
    }

    private List<Path> downloads() {
        try (Stream<Path> files = Files.list(dir.resolve("cache/mill/download"))) {
            return files.toList()
        }
    }

    private static void command(Path commands, String name, String content) {
        Path file = Files.writeString(commands.resolve(name), "#!/bin/sh\n$content\n")
        assert file.toFile().setExecutable(true)
    }
}
