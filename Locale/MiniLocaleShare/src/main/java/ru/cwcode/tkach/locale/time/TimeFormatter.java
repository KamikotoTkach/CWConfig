package ru.cwcode.tkach.locale.time;

import ru.cwcode.tkach.locale.Plural;

import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;

/**
 * Text of duration and time placeholders. Durations: no style — "2 ч 15 мин", {@code long} —
 * "2 часа 15 минут", {@code short} — "2:15:00", {@code full} — every non-zero unit. Instants: no
 * argument or a duration style — relative ("через 2 ч", "5 мин назад"), {@code date} — the configured
 * pattern, anything else — a {@link DateTimeFormatter} pattern.
 */
public final class TimeFormatter {
  public static final String LONG = "long";
  public static final String SHORT = "short";
  public static final String FULL = "full";
  public static final String DATE = "date";

  private static final Logger LOG = Logger.getLogger("MiniLocale");
  private static final long[] UNIT_SECONDS = {86_400, 3_600, 60, 1};

  private TimeFormatter() {
  }

  public static boolean isDurationStyle(String argument) {
    if (argument == null) return true;
    String style = argument.toLowerCase(Locale.ROOT);
    return style.equals(LONG) || style.equals(SHORT) || style.equals(FULL);
  }

  public static String duration(Duration duration, String style) {
    return duration(duration, style, TimeFormat.current());
  }

  /** Rounds up to whole seconds, so a pending second never shows as zero; the sign is dropped. */
  public static String duration(Duration duration, String style, TimeFormat format) {
    Duration positive = duration.abs();
    long totalSeconds = positive.getSeconds() + (positive.getNano() > 0 ? 1 : 0);
    String normalized = style == null ? "" : style.toLowerCase(Locale.ROOT);

    if (normalized.equals(SHORT)) return clock(totalSeconds);

    long[] amounts = new long[UNIT_SECONDS.length];
    long rest = totalSeconds;
    for (int i = 0; i < UNIT_SECONDS.length; i++) {
      amounts[i] = rest / UNIT_SECONDS[i];
      rest %= UNIT_SECONDS[i];
    }
    UnitNames[] names = {format.getDays(), format.getHours(), format.getMinutes(), format.getSeconds()};
    boolean words = normalized.equals(LONG);

    int first = 0;
    while (first < amounts.length - 1 && amounts[first] == 0) first++;
    int last = normalized.equals(FULL) ? amounts.length - 1 : Math.min(amounts.length - 1, first + format.getUnits() - 1);

    List<String> parts = new ArrayList<>();
    for (int i = first; i <= last; i++) {
      if (amounts[i] == 0) continue;
      parts.add(amounts[i] + " " + (words ? Plural.choose(amounts[i], names[i].getForms()) : names[i].getAbbreviation()));
    }
    if (parts.isEmpty()) parts.add("0 " + (words ? Plural.choose(0, names[3].getForms()) : names[3].getAbbreviation()));
    return String.join(" ", parts);
  }

  /** The value classes platform placeholder types register for: one type per class. */
  public static List<Class<?>> valueClasses() {
    List<Class<?>> classes = new ArrayList<>();
    classes.add(Duration.class);
    classes.add(DurationValue.class);
    classes.add(Instant.class);
    return classes;
  }

  /** Text of a {@link Duration}, {@link DurationValue} or {@link Instant} for the tag's first argument. */
  public static String text(Object value, String argument) {
    if (value instanceof Instant) return instant((Instant) value, argument);
    Duration duration = value instanceof DurationValue ? ((DurationValue) value).toDuration() : (Duration) value;
    return duration(duration, argument);
  }

  public static String instant(Instant when, String argument) {
    return instant(when, argument, TimeFormat.current(), Instant.now());
  }

  public static String instant(Instant when, String argument, TimeFormat format, Instant now) {
    if (isDurationStyle(argument)) return relative(when, argument, format, now);

    String pattern = argument.equalsIgnoreCase(DATE) ? format.getDatePattern() : argument;
    return absolute(when, pattern, format);
  }

  private static String relative(Instant when, String style, TimeFormat format, Instant now) {
    Duration difference = Duration.between(now, when);
    if (difference.abs().compareTo(Duration.ofSeconds(1)) < 0) return format.getNow();

    String template = difference.isNegative() ? format.getPast() : format.getFuture();
    return template.replace("<time>", duration(difference, style, format));
  }

  private static String absolute(Instant when, String pattern, TimeFormat format) {
    try {
      return DateTimeFormatter.ofPattern(pattern, format.locale()).withZone(format.zoneId()).format(when);
    } catch (RuntimeException e) {
      LOG.warning("Bad date pattern '" + pattern + "', using '" + format.getDatePattern() + "'");
      return DateTimeFormatter.ofPattern(format.getDatePattern(), format.locale()).withZone(format.zoneId()).format(when);
    }
  }

  private static String clock(long totalSeconds) {
    long hours = totalSeconds / 3_600;
    long minutes = totalSeconds % 3_600 / 60;
    long seconds = totalSeconds % 60;
    return hours > 0
           ? String.format("%d:%02d:%02d", hours, minutes, seconds)
           : String.format("%d:%02d", minutes, seconds);
  }
}
