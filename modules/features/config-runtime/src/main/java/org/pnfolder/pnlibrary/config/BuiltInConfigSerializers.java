package org.pnfolder.pnlibrary.config;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.URI;
import java.net.URL;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.pnfolder.pnlibrary.api.config.ConfigDocument;
import org.pnfolder.pnlibrary.api.config.ConfigSerializationContext;
import org.pnfolder.pnlibrary.api.config.ConfigSerializer;
import org.pnfolder.pnlibrary.api.config.ConfigLines;

/** Standard serializers available in every plugin configuration scope. */
final class BuiltInConfigSerializers {
    private static final Pattern COMPACT_DURATION =
            Pattern.compile("(?:[0-9]+ *(?:ms|mo|s|m|h|d|w|y) *)+", Pattern.CASE_INSENSITIVE);
    private static final Pattern DURATION_PART =
            Pattern.compile("([0-9]+) *(ms|mo|s|m|h|d|w|y)", Pattern.CASE_INSENSITIVE);

    private BuiltInConfigSerializers() {
    }

    /** Creates a mutable catalog that a scope may extend with plugin serializers. */
    @NotNull
    static LinkedHashMap<Class<?>, ConfigSerializer<?>> create() {
        LinkedHashMap<Class<?>, ConfigSerializer<?>> catalog = new LinkedHashMap<Class<?>, ConfigSerializer<?>>();
        catalog.put(UUID.class, text(UUID::fromString));
        catalog.put(Duration.class, durationSerializer());
        catalog.put(Instant.class, text(Instant::parse));
        catalog.put(LocalDate.class, text(LocalDate::parse));
        catalog.put(LocalDateTime.class, text(LocalDateTime::parse));
        catalog.put(OffsetDateTime.class, text(OffsetDateTime::parse));
        catalog.put(ZonedDateTime.class, text(ZonedDateTime::parse));
        catalog.put(URI.class, text(URI::create));
        catalog.put(URL.class, text(source -> {
            try {
                return URI.create(source).toURL();
            } catch (java.net.MalformedURLException error) {
                throw new IllegalArgumentException(error.getMessage(), error);
            }
        }));
        catalog.put(Path.class, text(Paths::get));
        catalog.put(Locale.class, localeSerializer());
        catalog.put(Pattern.class, text(Pattern::compile));
        catalog.put(BigDecimal.class, text(BigDecimal::new));
        catalog.put(BigInteger.class, text(BigInteger::new));
        catalog.put(ConfigDocument.class, documentSerializer());
        catalog.put(ConfigLines.class, configLinesSerializer());
        return catalog;
    }

    private static ConfigSerializer<ConfigLines> configLinesSerializer() {
        return new ConfigSerializer<ConfigLines>() {
            @Override
            @NotNull
            public Object serialize(@NotNull ConfigLines value, @NotNull ConfigSerializationContext context) {
                return value.toYaml();
            }

            @Override
            @NotNull
            public ConfigLines deserialize(@Nullable Object value, @NotNull ConfigSerializationContext context) {
                try {
                    return ConfigLines.from(value);
                } catch (IllegalArgumentException error) {
                    throw new IllegalArgumentException(error.getMessage() + " at " + context.getPath(), error);
                }
            }
        };
    }

    private static ConfigSerializer<ConfigDocument> documentSerializer() {
        return new ConfigSerializer<ConfigDocument>() {
            @Override
            @NotNull
            public Object serialize(@NotNull ConfigDocument value, @NotNull ConfigSerializationContext context) {
                return value.toMap();
            }

            @Override
            @NotNull
            public ConfigDocument deserialize(@Nullable Object value, @NotNull ConfigSerializationContext context) {
                if (value != null && !(value instanceof Map)) {
                    throw new IllegalArgumentException("A section is expected at " + context.getPath());
                }
                Map<String, Object> section = new LinkedHashMap<String, Object>();
                if (value != null) {
                    ((Map<?, ?>) value).forEach((key, item) -> section.put(String.valueOf(key), item));
                }
                return new ConfigDocument(section);
            }
        };
    }

    /**
     * Writes {@code 1m}, {@code 1h30m}, {@code 700ms}, {@code 30d}; reads those, {@code w} weeks, {@code mo} months
     * of 30 days, {@code y} years of 365 days, a bare number of seconds and ISO {@code PT1M}.
     */
    private static ConfigSerializer<Duration> durationSerializer() {
        return new ConfigSerializer<Duration>() {
            @Override
            @NotNull
            public Object serialize(@NotNull Duration value, @NotNull ConfigSerializationContext context) {
                return formatDuration(value);
            }

            @Override
            @NotNull
            public Duration deserialize(@Nullable Object value, @NotNull ConfigSerializationContext context) {
                if (value == null) {
                    throw new IllegalStateException("Value cannot be null");
                }
                if (value instanceof Number) {
                    return Duration.ofSeconds(((Number) value).longValue());
                }
                return parseDuration(value.toString());
            }
        };
    }

    static String formatDuration(Duration value) {
        if (value.isNegative()) {
            return value.toString();
        }
        long millis = value.toMillis();
        if (millis == 0) {
            return "0s";
        }
        StringBuilder out = new StringBuilder();
        long[] sizes = {86_400_000L, 3_600_000L, 60_000L, 1_000L, 1L};
        String[] units = {"d", "h", "m", "s", "ms"};
        for (int i = 0; i < sizes.length; i++) {
            long amount = millis / sizes[i];
            if (amount > 0) {
                out.append(amount).append(units[i]);
                millis -= amount * sizes[i];
            }
        }
        return out.toString();
    }

    private static Duration parseDuration(String value) {
        String source = value.trim();
        if (source.matches("[0-9]+")) {
            return Duration.ofSeconds(Long.parseLong(source));
        }
        if (!COMPACT_DURATION.matcher(source).matches()) {
            try {
                return Duration.parse(source.toUpperCase(Locale.ROOT));
            } catch (java.time.format.DateTimeParseException error) {
                throw new IllegalArgumentException("Unknown time '" + value
                        + "'. Use ms, s, m, h, d, w, mo, y, for example 5s, 1h30m, 2w.", error);
            }
        }
        Duration total = Duration.ZERO;
        Matcher part = DURATION_PART.matcher(source);
        while (part.find()) {
            long amount = Long.parseLong(part.group(1));
            switch (part.group(2).toLowerCase(Locale.ROOT)) {
                case "ms":
                    total = total.plusMillis(amount);
                    break;
                case "s":
                    total = total.plusSeconds(amount);
                    break;
                case "m":
                    total = total.plusMinutes(amount);
                    break;
                case "h":
                    total = total.plusHours(amount);
                    break;
                case "w":
                    total = total.plusDays(Math.multiplyExact(amount, 7L));
                    break;
                case "mo":
                    total = total.plusDays(Math.multiplyExact(amount, 30L));
                    break;
                case "y":
                    total = total.plusDays(Math.multiplyExact(amount, 365L));
                    break;
                default:
                    total = total.plusDays(amount);
            }
        }
        return total;
    }

    private static ConfigSerializer<Locale> localeSerializer() {
        return new ConfigSerializer<Locale>() {
            @Override
            @NotNull
            public Object serialize(@NotNull Locale value, @NotNull ConfigSerializationContext context) {
                return value.toLanguageTag();
            }

            @Override
            @NotNull
            public Locale deserialize(@Nullable Object value, @NotNull ConfigSerializationContext context) {
                return Locale.forLanguageTag(value == null ? "" : value.toString());
            }
        };
    }

    private static <T> ConfigSerializer<T> text(Function<String, T> parser) {
        return new ConfigSerializer<T>() {
            @Override
            @NotNull
            public Object serialize(@NotNull T value, @NotNull ConfigSerializationContext context) {
                return value.toString();
            }

            @Override
            @NotNull
            public T deserialize(@Nullable Object value, @NotNull ConfigSerializationContext context) {
                if (value == null) {
                    throw new IllegalStateException("Value cannot be null");
                }
                return parser.apply(value.toString());
            }
        };
    }
}
