package org.leavesmc.leaves.config;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.leavesmc.leaves.LeavesConfig;
import org.leavesmc.leaves.LeavesLogger;
import org.leavesmc.leaves.config.annotations.GlobalConfig;
import org.leavesmc.leaves.config.annotations.GlobalConfigCategory;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public final class AnnotatedYamlConfigWriter {

    private static final String INDENT = "  ";

    private AnnotatedYamlConfigWriter() {
    }

    public static void save(@NotNull java.io.File file) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add("# " + LeavesConfig.CONFIG_HEADER);
        lines.add("");
        lines.add("config-version: " + LeavesConfig.CURRENT_CONFIG_VERSION);
        lines.add("settings:");

        for (Field field : LeavesConfig.class.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers())) {
                continue;
            }
            field.setAccessible(true);
            GlobalConfigCategory globalCategory = field.getType().getAnnotation(GlobalConfigCategory.class);
            if (globalCategory != null) {
                writeCategory(lines, field, globalCategory, null, 1, "settings.");
            }
        }

        Files.writeString(file.toPath(), String.join(System.lineSeparator(), lines) + System.lineSeparator(), StandardCharsets.UTF_8);
    }

    private static void writeCategory(
        @NotNull List<String> lines,
        @NotNull Field categoryField,
        @NotNull GlobalConfigCategory globalCategory,
        @Nullable Object upstreamField,
        int indentLevel,
        @NotNull String upstreamPath
    ) {
        try {
            Object category = categoryField.get(upstreamField);
            appendComments(lines, globalCategory.comment(), indentLevel);
            lines.add(indent(indentLevel) + globalCategory.value() + ":");

            String categoryPath = upstreamPath + globalCategory.value() + ".";
            for (Field field : categoryField.getType().getDeclaredFields()) {
                writeField(lines, field, category, indentLevel + 1, categoryPath);
            }
        } catch (Exception e) {
            LeavesLogger.LOGGER.error("Failure to render leaves config category {}", globalCategory.value(), e);
        }
    }

    private static void writeField(
        @NotNull List<String> lines,
        @NotNull Field field,
        @Nullable Object upstreamField,
        int indentLevel,
        @NotNull String upstreamPath
    ) {
        if (upstreamField == null && !Modifier.isStatic(field.getModifiers())) {
            return;
        }

        field.setAccessible(true);

        GlobalConfig globalConfig = field.getAnnotation(GlobalConfig.class);
        if (globalConfig != null) {
            writeConfig(lines, field, globalConfig, upstreamField, indentLevel, upstreamPath);
            return;
        }

        GlobalConfigCategory globalCategory = field.getType().getAnnotation(GlobalConfigCategory.class);
        if (globalCategory != null) {
            writeCategory(lines, field, globalCategory, upstreamField, indentLevel, upstreamPath);
        }
    }

    private static void writeConfig(
        @NotNull List<String> lines,
        @NotNull Field field,
        @NotNull GlobalConfig globalConfig,
        @Nullable Object upstreamField,
        int indentLevel,
        @NotNull String upstreamPath
    ) {
        try {
            VerifiedConfig verifiedConfig = VerifiedConfig.build(globalConfig, field, upstreamField, upstreamPath);
            Object savedValue = LeavesConfig.config.get(verifiedConfig.path());
            if (savedValue == null) {
                savedValue = verifiedConfig.validator().saveConvert(field.get(upstreamField));
            }

            appendComments(lines, globalConfig.comment(), indentLevel);
            writeValue(lines, globalConfig.value(), savedValue, indentLevel);
        } catch (Exception e) {
            LeavesLogger.LOGGER.error("Failure to render leaves config {}", upstreamPath + globalConfig.value(), e);
        }
    }

    private static void appendComments(@NotNull List<String> lines, String[] comments, int indentLevel) {
        for (String comment : comments) {
            if (comment == null || comment.isBlank()) {
                continue;
            }
            lines.add(indent(indentLevel) + "# " + comment);
        }
    }

    @SuppressWarnings("unchecked")
    private static void writeValue(@NotNull List<String> lines, @NotNull String key, @Nullable Object value, int indentLevel) {
        String prefix = indent(indentLevel) + key + ":";

        if (value instanceof List<?> list) {
            lines.add(prefix);
            if (list.isEmpty()) {
                return;
            }
            for (Object element : list) {
                writeListEntry(lines, element, indentLevel + 1);
            }
            return;
        }

        lines.add(prefix + " " + serializeScalar(value));
    }

    private static void writeListEntry(@NotNull List<String> lines, @Nullable Object value, int indentLevel) {
        String prefix = indent(indentLevel) + "-";
        if (value instanceof List<?> nestedList) {
            lines.add(prefix);
            for (Object element : nestedList) {
                writeListEntry(lines, element, indentLevel + 1);
            }
            return;
        }

        lines.add(prefix + " " + serializeScalar(value));
    }

    private static String serializeScalar(@Nullable Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof Enum<?> enumValue) {
            return enumValue.name();
        }
        if (value instanceof Number || value instanceof Boolean) {
            return String.valueOf(value);
        }

        String stringValue = String.valueOf(value);
        if (stringValue.isEmpty()) {
            return "''";
        }
        if (isPlainString(stringValue)) {
            return stringValue;
        }
        return "'" + stringValue.replace("'", "''") + "'";
    }

    private static boolean isPlainString(@NotNull String value) {
        if (!value.matches("[A-Za-z0-9_./:+\\-]+")) {
            return false;
        }
        return !switch (value.toLowerCase()) {
            case "true", "false", "null", "~" -> true;
            default -> value.matches("-?\\d+(\\.\\d+)?");
        };
    }

    private static String indent(int indentLevel) {
        return INDENT.repeat(Math.max(0, indentLevel));
    }
}
