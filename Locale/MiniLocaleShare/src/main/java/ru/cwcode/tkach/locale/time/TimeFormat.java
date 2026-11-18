package ru.cwcode.tkach.locale.time;

import java.time.ZoneId;
import java.util.Locale;
import java.util.logging.Logger;

/**
 * Unit names and templates for duration and time placeholders, one set per server. The CWConfig
 * plugin loads it from {@code TimeFormat.yml} and installs it with {@link #setCurrent}.
 */
public class TimeFormat {
  private static final Logger LOG = Logger.getLogger("MiniLocale");
  private static volatile TimeFormat current = new TimeFormat();

  UnitNames days = new UnitNames("д", "день", "дня", "дней");
  UnitNames hours = new UnitNames("ч", "час", "часа", "часов");
  UnitNames minutes = new UnitNames("мин", "минута", "минуты", "минут");
  UnitNames seconds = new UnitNames("сек", "секунда", "секунды", "секунд");
  /** How many of the largest non-zero units the default and {@code long} formats show. */
  int units = 2;
  String future = "через <time>";
  String past = "<time> назад";
  String now = "сейчас";
  String datePattern = "dd.MM.yyyy HH:mm";
  /** Empty means the server's zone. */
  String zone = "";
  String language = "ru";

  public static TimeFormat current() {
    return current;
  }

  public static void setCurrent(TimeFormat format) {
    current = format == null ? new TimeFormat() : format;
  }

  public UnitNames getDays() {
    return days;
  }

  public UnitNames getHours() {
    return hours;
  }

  public UnitNames getMinutes() {
    return minutes;
  }

  public UnitNames getSeconds() {
    return seconds;
  }

  public int getUnits() {
    return Math.max(1, units);
  }

  public String getFuture() {
    return future;
  }

  public String getPast() {
    return past;
  }

  public String getNow() {
    return now;
  }

  public String getDatePattern() {
    return datePattern;
  }

  public ZoneId zoneId() {
    if (zone == null || zone.trim().isEmpty()) return ZoneId.systemDefault();
    try {
      return ZoneId.of(zone);
    } catch (RuntimeException e) {
      LOG.warning("Unknown time zone '" + zone + "', using the server's zone");
      return ZoneId.systemDefault();
    }
  }

  public Locale locale() {
    return language == null || language.trim().isEmpty() ? Locale.getDefault() : Locale.forLanguageTag(language);
  }
}
