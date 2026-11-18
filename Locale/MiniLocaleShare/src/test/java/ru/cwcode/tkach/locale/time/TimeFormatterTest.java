package ru.cwcode.tkach.locale.time;

import org.junit.Test;
import ru.cwcode.tkach.locale.Plural;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class TimeFormatterTest {
  private static final List<String> HOURS = Arrays.asList("час", "часа", "часов");
  private final TimeFormat format = moscow();

  @Test
  public void russianPlural() {
    assertEquals("час", Plural.choose(1, HOURS));
    assertEquals("часа", Plural.choose(3, HOURS));
    assertEquals("часов", Plural.choose(5, HOURS));
    assertEquals("часов", Plural.choose(11, HOURS));
    assertEquals("часов", Plural.choose(112, HOURS));
    assertEquals("час", Plural.choose(21, HOURS));
    assertEquals("часа", Plural.choose(-22, HOURS));
    assertEquals("часов", Plural.choose(0, HOURS));
    assertEquals("hours", Plural.choose(2, Arrays.asList("hour", "hours")));
    assertEquals("hour", Plural.choose(1, Arrays.asList("hour", "hours")));
    assertEquals("x", Plural.choose(7, Arrays.asList("x")));
  }

  @Test
  public void defaultStyleShowsTwoLargestUnits() {
    assertEquals("2 ч 15 мин", duration(Duration.ofSeconds(2 * 3600 + 15 * 60 + 40), null));
    assertEquals("1 д 3 ч", duration(Duration.ofHours(27).plusMinutes(5), null));
    assertEquals("45 сек", duration(Duration.ofSeconds(45), null));
  }

  @Test
  public void zeroUnitsInsideTheWindowAreSkipped() {
    assertEquals("2 ч", duration(Duration.ofHours(2).plusSeconds(5), null));
    assertEquals("1 д 2 ч 5 сек", duration(Duration.ofDays(1).plusHours(2).plusSeconds(5), "full"));
  }

  @Test
  public void longStyleDeclines() {
    assertEquals("2 часа 15 минут", duration(Duration.ofMinutes(135), "long"));
    assertEquals("1 минута 1 секунда", duration(Duration.ofSeconds(61), "LONG"));
    assertEquals("21 день", duration(Duration.ofDays(21), "long"));
  }

  @Test
  public void shortStyleIsClock() {
    assertEquals("2:15:00", duration(Duration.ofMinutes(135), "short"));
    assertEquals("15:07", duration(Duration.ofSeconds(15 * 60 + 7), "short"));
    assertEquals("26:00:00", duration(Duration.ofHours(26), "short"));
    assertEquals("0:00", duration(Duration.ZERO, "short"));
  }

  @Test
  public void zeroAndRounding() {
    assertEquals("0 сек", duration(Duration.ZERO, null));
    assertEquals("0 секунд", duration(Duration.ZERO, "long"));
    assertEquals("1 сек", duration(Duration.ofMillis(1), null));
    assertEquals("5 мин", duration(Duration.ofMinutes(-5), null));
  }

  @Test
  public void unknownStyleFallsBackToDefault() {
    assertEquals("5 мин", duration(Duration.ofMinutes(5), "whatever"));
  }

  @Test
  public void instantRelative() {
    Instant now = Instant.parse("2026-11-18T12:00:00Z");
    assertEquals("через 2 ч 15 мин", TimeFormatter.instant(now.plusSeconds(8100), null, format, now));
    assertEquals("5 минут назад", TimeFormatter.instant(now.minusSeconds(300), "long", format, now));
    assertEquals("сейчас", TimeFormatter.instant(now.plusMillis(300), null, format, now));
    assertEquals("через 1:00", TimeFormatter.instant(now.plusSeconds(60), "short", format, now));
  }

  @Test
  public void instantAbsoluteUsesConfiguredZone() {
    Instant when = Instant.parse("2026-11-18T21:30:00Z");
    assertEquals("19.11.2026 00:30", TimeFormatter.instant(when, "date", format, when));
    assertEquals("19 нояб.", TimeFormatter.instant(when, "d MMM", format, when));
    assertEquals("19.11.2026 00:30", TimeFormatter.instant(when, "dd.MM.yyyy HH:mm 'bad", format, when));
  }

  @Test
  public void durationValueIsFormattedLikeDuration() {
    TimeFormat previous = TimeFormat.current();
    TimeFormat.setCurrent(format);
    try {
      DurationValue value = () -> Duration.ofMinutes(90);
      assertEquals("1 ч 30 мин", TimeFormatter.text(value, null));
    } finally {
      TimeFormat.setCurrent(previous);
    }
  }

  private String duration(Duration duration, String style) {
    return TimeFormatter.duration(duration, style, format);
  }

  private static TimeFormat moscow() {
    TimeFormat format = new TimeFormat();
    format.zone = "Europe/Moscow";
    return format;
  }
}
