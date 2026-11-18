package ru.cwcode.tkach.config.data.time;

import ru.cwcode.tkach.locale.time.DurationValue;

import java.time.Duration;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A duration written in yml as {@code 30s}, {@code 5m}, {@code 2h}, {@code 1d}, {@code 10t} (ticks),
 * {@code 500ms} or a combination ({@code 1h 30m}). A bare number means seconds. The text is written
 * back as it was read, so {@code 90m} stays {@code 90m}; values made in code use the canonical form.
 * In messages it is formatted like a {@link Duration} ({@code <left>}, {@code <left:long>}).
 */
public final class TimeSpan implements DurationValue, Comparable<TimeSpan> {
  public static final TimeSpan ZERO = new TimeSpan(0, "0s");

  private static final long MILLIS_PER_TICK = 50;
  private static final Pattern BARE_NUMBER = Pattern.compile("\\d+");
  private static final Pattern PART = Pattern.compile("(\\d+)\\s*(ms|t|s|m|h|d)", Pattern.CASE_INSENSITIVE);
  private static final String[] CANONICAL_UNITS = {"d", "h", "m", "s", "ms"};
  private static final long[] CANONICAL_MILLIS = {86_400_000, 3_600_000, 60_000, 1_000, 1};

  private final long millis;
  private final String text;

  private TimeSpan(long millis, String text) {
    this.millis = millis;
    this.text = text;
  }

  /** @throws IllegalArgumentException with the reason, for a config load error */
  public static TimeSpan parse(String text) {
    if (text == null) throw new IllegalArgumentException("Duration is empty");
    String trimmed = text.trim();
    if (trimmed.isEmpty()) throw new IllegalArgumentException("Duration is empty");

    if (BARE_NUMBER.matcher(trimmed).matches()) {
      return new TimeSpan(Math.multiplyExact(Long.parseLong(trimmed), 1_000L), trimmed);
    }

    Matcher matcher = PART.matcher(trimmed);
    long total = 0;
    int position = 0;
    while (matcher.find()) {
      if (!trimmed.substring(position, matcher.start()).isBlank()) break;
      total = Math.addExact(total, Math.multiplyExact(Long.parseLong(matcher.group(1)), unitMillis(matcher.group(2))));
      position = matcher.end();
    }
    if (position == 0 || position != trimmed.length()) {
      throw new IllegalArgumentException("Bad duration '" + text + "': expected like 30s, 5m, 2h, 1d, 10t, 500ms or 1h 30m");
    }
    return new TimeSpan(total, trimmed);
  }

  public static TimeSpan of(Duration duration) {
    return ofMillis(duration.toMillis());
  }

  public static TimeSpan ofMillis(long millis) {
    if (millis < 0) throw new IllegalArgumentException("Negative duration: " + millis + " ms");
    return new TimeSpan(millis, canonical(millis));
  }

  public static TimeSpan ofTicks(long ticks) {
    return ofMillis(Math.multiplyExact(ticks, MILLIS_PER_TICK));
  }

  public static TimeSpan ofSeconds(long seconds) {
    return ofMillis(Math.multiplyExact(seconds, 1_000L));
  }

  public static TimeSpan ofMinutes(long minutes) {
    return ofMillis(Math.multiplyExact(minutes, 60_000L));
  }

  public static TimeSpan ofHours(long hours) {
    return ofMillis(Math.multiplyExact(hours, 3_600_000L));
  }

  public long millis() {
    return millis;
  }

  /** Whole ticks, rounded down. */
  public long ticks() {
    return millis / MILLIS_PER_TICK;
  }

  /** Whole seconds, rounded down. */
  public long seconds() {
    return millis / 1_000;
  }

  @Override
  public Duration toDuration() {
    return Duration.ofMillis(millis);
  }

  public boolean isZero() {
    return millis == 0;
  }

  /** The text as written in yml, or the canonical form for values made in code. */
  public String text() {
    return text;
  }

  @Override
  public int compareTo(TimeSpan other) {
    return Long.compare(millis, other.millis);
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof TimeSpan span && span.millis == millis;
  }

  @Override
  public int hashCode() {
    return Long.hashCode(millis);
  }

  @Override
  public String toString() {
    return text;
  }

  private static long unitMillis(String unit) {
    return switch (unit.toLowerCase(Locale.ROOT)) {
      case "ms" -> 1;
      case "t" -> MILLIS_PER_TICK;
      case "s" -> 1_000;
      case "m" -> 60_000;
      case "h" -> 3_600_000;
      default -> 86_400_000;
    };
  }

  private static String canonical(long millis) {
    if (millis == 0) return "0s";
    StringBuilder builder = new StringBuilder();
    long rest = millis;
    for (int i = 0; i < CANONICAL_UNITS.length; i++) {
      long amount = rest / CANONICAL_MILLIS[i];
      rest %= CANONICAL_MILLIS[i];
      if (amount == 0) continue;
      if (!builder.isEmpty()) builder.append(' ');
      builder.append(amount).append(CANONICAL_UNITS[i]);
    }
    return builder.toString();
  }
}
