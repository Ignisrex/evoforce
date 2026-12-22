package com.silverignis.lwjgl3;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Mirror Java output to a separate file per launch, including uncaught exception reports. */
final class PlaytestLog {
    private PlaytestLog() {}

    private static Path directory = Path.of("").toAbsolutePath();

    static Path directory() { return directory; }

    static void install() {
        try {
            // The Windows launcher loads the game JAR beside evoforce.exe, even from a shortcut.
            var location = PlaytestLog.class.getProtectionDomain().getCodeSource().getLocation();
            if ("file".equals(location.getProtocol())) {
                Path jar = Path.of(location.toURI());
                if (Files.isRegularFile(jar)) directory = jar.getParent();
            }
            if (directory.endsWith("assets") && Files.isDirectory(directory.resolve("../core"))) {
                directory = Files.createDirectories(directory.resolve("../build/logs").normalize());
            }
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss-SSS"));
            String name = "Evoforce-" + stamp + "-" + ProcessHandle.current().pid() + ".log";
            OutputStream stream;
            try {
                stream = Files.newOutputStream(directory.resolve(name));
            } catch (IOException denied) {
                directory = Files.createDirectories(Path.of(System.getProperty("user.home"), "Evoforce"));
                stream = Files.newOutputStream(directory.resolve(name));
            }
            Path path = directory.resolve(name);
            var file = new PrintStream(stream, true, StandardCharsets.UTF_8);
            System.setOut(mirror(System.out, file));
            System.setErr(mirror(System.err, file));
            System.out.println("Evoforce " + Instant.now() + " | log " + path);
            System.out.println(System.getProperty("os.name") + " " + System.getProperty("os.arch")
                + " | Java " + Runtime.version());
        } catch (IOException | java.net.URISyntaxException | RuntimeException failure) {
            System.err.println("Could not start file logging. Continuing with console output.");
            failure.printStackTrace();
        }
    }

    private static PrintStream mirror(PrintStream console, PrintStream file) {
        return new PrintStream(new OutputStream() {
            @Override public void write(int b) {
                file.write(b);
                console.write(b);
            }

            @Override public void write(byte[] bytes, int offset, int length) {
                file.write(bytes, offset, length);
                console.write(bytes, offset, length);
            }

            @Override public void flush() {
                file.flush();
                console.flush();
            }
        }, true, StandardCharsets.UTF_8);
    }
}
