// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params;

import com.botmaker.bot.Coordinate;

import java.io.IOException;
import java.io.InputStream;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * A parameter's identity (2026-12-04, spec {@code 2026-12-04-params-variants-design.md}): who declares it and the
 * constant its mark names, {@code (com.farm:Farm, DELAY)} or {@code (com.github.BotMakerDev:botmaker-sdk, CONFIDENCE)}.
 * Neither a class nor a method name is part of it, so a rename or a move keeps it, and nothing that keeps a value by it
 * knows whether the owner is a bot or a plugin.
 *
 * @param owner the declaring bot or plugin
 * @param id    the mark's constant, {@code DELAY}
 */
public record ParamKey(Coordinate owner, String id) {

    /** The system property a host sets on a bot's run: the bot's own {@code groupId:artifactId}. */
    public static final String BOT_PROPERTY = "botmaker.bot";

    /** The contract's meta-annotation of a plugin's marker, named because this module depends on nothing. */
    private static final String PLUGIN_MARKER = "com.botmaker.plugin.api.managed.ManagedMarker";

    private static final Map<Class<?>, Optional<Coordinate>> PLUGIN_OWNERS = new ConcurrentHashMap<>();

    public ParamKey {
        Objects.requireNonNull(owner, "owner");
        if (id == null || id.isBlank()) throw new IllegalArgumentException("A parameter key needs an id: " + owner);
    }

    /**
     * The key of {@code parameter} in a running bot, read off its one mark: the bot's own marker (meta-annotated
     * {@link Param.Marker}), owned by {@link #BOT_PROPERTY}, or a plugin's, owned by the coordinate of the plugin's
     * jar. Empty for a method with no mark, with two, or whose owner this JVM cannot tell.
     */
    public static Optional<ParamKey> of(Method parameter) {
        List<Annotation> marks = new ArrayList<>();
        for (Annotation annotation : parameter.getAnnotations()) {
            if (isMarker(annotation.annotationType())) marks.add(annotation);
        }
        if (marks.size() != 1) return Optional.empty();
        Annotation mark = marks.getFirst();
        Optional<String> id = constant(mark);
        Optional<Coordinate> owner = mark.annotationType().isAnnotationPresent(Param.Marker.class)
                ? libraryOwner(mark.annotationType()).or(ParamKey::botOwner)
                : pluginOwner(mark.annotationType());
        return owner.flatMap(who -> id.map(constant -> new ParamKey(who, constant)));
    }

    /** {@code com.farm:Farm#DELAY}, as a refusal names the key. */
    @Override
    public String toString() {
        return owner + "#" + id;
    }

    /** The running bot's coordinate, as the host set {@link #BOT_PROPERTY}; empty when unset or not one. */
    private static Optional<Coordinate> botOwner() {
        String text = System.getProperty(BOT_PROPERTY);
        if (text == null || text.isBlank()) return Optional.empty();
        try {
            return Optional.of(Coordinate.parse(text));
        } catch (IllegalArgumentException garbled) {
            return Optional.empty();
        }
    }

    private static boolean isMarker(Class<? extends Annotation> type) {
        if (type.isAnnotationPresent(Param.Marker.class)) return true;
        for (Annotation meta : type.getAnnotations()) {
            if (meta.annotationType().getName().equals(PLUGIN_MARKER)) return true;
        }
        return false;
    }

    /** The name of the enum constant {@code mark}'s {@code value()} holds. */
    private static Optional<String> constant(Annotation mark) {
        try {
            Object value = mark.annotationType().getMethod("value").invoke(mark);
            return value instanceof Enum<?> constant ? Optional.of(constant.name()) : Optional.empty();
        } catch (ReflectiveOperationException | RuntimeException none) {
            return Optional.empty();
        }
    }

    /**
     * The coordinate of the plugin whose jar holds {@code marker}: the one {@code META-INF/maven/<g>/<a>/pom.xml} that
     * declares {@code <botmaker.plugin>}, else the jar's only pom.
     */
    private static Optional<Coordinate> pluginOwner(Class<?> marker) {
        return PLUGIN_OWNERS.computeIfAbsent(marker, ParamKey::readPluginOwner);
    }

    private static Optional<Coordinate> readPluginOwner(Class<?> marker) {
        List<Pom> poms = pomsBeside(marker);
        Optional<Pom> declaring = poms.stream().filter(Pom::declaresPlugin).findFirst();
        if (declaring.isPresent()) return Optional.of(declaring.get().coordinate());
        return poms.size() == 1 ? Optional.of(poms.getFirst().coordinate()) : Optional.empty();
    }

    /**
     * The coordinate of the library-bot whose classes hold the bot marker {@code marker} (plan phase 5h): the host
     * compiles a linked library with its pom as {@code META-INF/maven/<g>/<a>/pom.xml}, so the library owns its ids in
     * every bot that links it. Only a pom declaring {@code <botmaker.library>} counts: the running bot's own marker,
     * whose classes carry no such pom, is {@link #BOT_PROPERTY}'s.
     */
    private static Optional<Coordinate> libraryOwner(Class<?> marker) {
        return LIBRARY_OWNERS.computeIfAbsent(marker, type -> pomsBeside(type).stream()
                .filter(Pom::declaresLibrary).findFirst().map(Pom::coordinate));
    }

    private static final Map<Class<?>, Optional<Coordinate>> LIBRARY_OWNERS = new ConcurrentHashMap<>();
    private static final Pattern LIBRARY = Pattern.compile(
            "<botmaker\\.library>\\s*true\\s*</botmaker\\.library>", Pattern.CASE_INSENSITIVE);

    /** The poms of the jar or folder {@code type} was loaded from; none when it cannot be read. */
    private static List<Pom> pomsBeside(Class<?> type) {
        CodeSource source = type.getProtectionDomain() == null ? null : type.getProtectionDomain().getCodeSource();
        if (source == null || source.getLocation() == null) return List.of();
        try {
            Path where = Path.of(source.getLocation().toURI());
            return Files.isDirectory(where) ? folderPoms(where) : jarPoms(where);
        } catch (IOException | URISyntaxException | RuntimeException unreadable) {
            return List.of();
        }
    }

    /** One {@code META-INF/maven/<g>/<a>/pom.xml}. */
    private record Pom(String group, String artifact, String text) {

        static Optional<Pom> at(String path, String text) {
            String[] parts = path.split("/");
            if (parts.length != 5 || !parts[0].equals("META-INF") || !parts[1].equals("maven")
                    || !parts[4].equals("pom.xml")) {
                return Optional.empty();
            }
            return Optional.of(new Pom(parts[2], parts[3], text));
        }

        Coordinate coordinate() {
            return Coordinate.of(group, artifact);
        }

        boolean declaresPlugin() {
            return text.contains("<botmaker.plugin>");
        }

        /** As the host reads it: the property's text, trimmed, {@code true} in any case. */
        boolean declaresLibrary() {
            return LIBRARY.matcher(text).find();
        }
    }

    private static List<Pom> jarPoms(Path jar) throws IOException {
        List<Pom> out = new ArrayList<>();
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            for (ZipEntry entry : zip.stream().toList()) {
                if (!entry.getName().startsWith("META-INF/maven/") || !entry.getName().endsWith("/pom.xml")) continue;
                try (InputStream in = zip.getInputStream(entry)) {
                    Pom.at(entry.getName(), new String(in.readAllBytes(), StandardCharsets.UTF_8)).ifPresent(out::add);
                }
            }
        }
        return out;
    }

    private static List<Pom> folderPoms(Path folder) throws IOException {
        Path maven = folder.resolve("META-INF/maven");
        if (!Files.isDirectory(maven)) return List.of();
        List<Pom> out = new ArrayList<>();
        try (Stream<Path> files = Files.walk(maven, 3)) {
            for (Path pom : files.filter(path -> path.getFileName().toString().equals("pom.xml")).toList()) {
                String relative = folder.relativize(pom).toString().replace('\\', '/');
                Pom.at(relative, Files.readString(pom)).ifPresent(out::add);
            }
        }
        return out;
    }
}
