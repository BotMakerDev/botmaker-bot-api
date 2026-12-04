// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params;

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
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * A parameter's identity (2026-12-04, spec {@code 2026-12-04-params-variants-design.md}): who declares it and the
 * constant its mark names, {@code (com.farm:Farm, DELAY)} or {@code (com.github.BotMakerDev:botmaker-sdk, CONFIDENCE)}.
 * Neither a class nor a method name is part of it, so a rename or a move keeps it, and nothing that keeps a value by it
 * knows whether the owner is a bot or a plugin. {@link #text()} is for files and the wire only.
 *
 * @param owner the declaring bot's or plugin's {@code groupId:artifactId}
 * @param id    the mark's constant, {@code DELAY}
 */
public record ParamKey(String owner, String id) {

    /** The system property a host sets on a bot's run: the bot's own {@code groupId:artifactId}. */
    public static final String BOT_PROPERTY = "botmaker.bot";

    /** The contract's meta-annotation of a plugin's marker, named because this module depends on nothing. */
    private static final String PLUGIN_MARKER = "com.botmaker.plugin.api.managed.ManagedMarker";

    private static final Map<Class<?>, Optional<String>> PLUGIN_OWNERS = new ConcurrentHashMap<>();

    public ParamKey {
        if (owner == null || owner.isBlank() || id == null || id.isBlank()) {
            throw new IllegalArgumentException("A parameter key needs an owner and an id: " + owner + "#" + id);
        }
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
        Optional<String> owner = mark.annotationType().isAnnotationPresent(Param.Marker.class)
                ? Optional.ofNullable(System.getProperty(BOT_PROPERTY)).filter(text -> !text.isBlank())
                : pluginOwner(mark.annotationType());
        return owner.flatMap(who -> id.map(constant -> new ParamKey(who, constant)));
    }

    /** {@code owner#id}, how a file or the wire carries the key: {@code com.farm:Farm#DELAY}. */
    public String text() {
        return owner + "#" + id;
    }

    /**
     * The key {@code text} spells.
     *
     * @throws IllegalArgumentException when it is not {@code owner#id}
     */
    public static ParamKey parse(String text) {
        int hash = text.lastIndexOf('#');
        if (hash <= 0 || hash == text.length() - 1) {
            throw new IllegalArgumentException("Not a parameter key: " + text);
        }
        return new ParamKey(text.substring(0, hash), text.substring(hash + 1));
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
    private static Optional<String> pluginOwner(Class<?> marker) {
        return PLUGIN_OWNERS.computeIfAbsent(marker, ParamKey::readPluginOwner);
    }

    private static Optional<String> readPluginOwner(Class<?> marker) {
        CodeSource source = marker.getProtectionDomain() == null ? null : marker.getProtectionDomain().getCodeSource();
        if (source == null || source.getLocation() == null) return Optional.empty();
        try {
            Path where = Path.of(source.getLocation().toURI());
            List<Pom> poms = Files.isDirectory(where) ? folderPoms(where) : jarPoms(where);
            Optional<Pom> declaring = poms.stream().filter(Pom::declaresPlugin).findFirst();
            if (declaring.isPresent()) return Optional.of(declaring.get().coordinate());
            return poms.size() == 1 ? Optional.of(poms.getFirst().coordinate()) : Optional.empty();
        } catch (IOException | URISyntaxException | RuntimeException unreadable) {
            return Optional.empty();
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

        String coordinate() {
            return group + ":" + artifact;
        }

        boolean declaresPlugin() {
            return text.contains("<botmaker.plugin>");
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
