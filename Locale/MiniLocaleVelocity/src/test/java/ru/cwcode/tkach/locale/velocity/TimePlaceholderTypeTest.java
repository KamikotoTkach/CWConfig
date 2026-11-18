package ru.cwcode.tkach.locale.velocity;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.BeforeClass;
import org.junit.Test;
import ru.cwcode.tkach.locale.Placeholders;
import ru.cwcode.tkach.locale.platform.MiniLocale;
import ru.cwcode.tkach.locale.time.DurationValue;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class TimePlaceholderTypeTest {
  private static MiniLocaleVelocity locale;

  @BeforeClass
  public static void setUp() {
    locale = new MiniLocaleVelocity(null);
    MiniLocale.setInstance(locale);
  }

  @Test
  public void durationFormats() {
    Placeholders placeholders = locale.emptyPlaceholders().add("left", Duration.ofMinutes(135));

    assertEquals("2 ч 15 мин | 2 часа 15 минут | 2:15:00", render("<left> | <left:long> | <left:short>", placeholders));
  }

  @Test
  public void durationValueUsesTheSameFormats() {
    DurationValue cooldown = () -> Duration.ofSeconds(90);

    assertEquals("1 минута 30 секунд", render("<cd:long>", locale.emptyPlaceholders().add("cd", cooldown)));
  }

  @Test
  public void instantIsRelativeOrFormatted() {
    Placeholders placeholders = locale.emptyPlaceholders()
                                      .add("soon", Instant.now().plusSeconds(3 * 3600 + 90))
                                      .add("at", Instant.parse("2026-11-18T09:00:00Z"));

    assertEquals("через 3 ч 1 мин", render("<soon>", placeholders));
    assertEquals("2026", render("<at:'yyyy'>", placeholders));
  }

  @Test
  public void otherTemporalsStillUseDateFormatter() {
    Placeholders placeholders = locale.emptyPlaceholders().add("day", LocalDate.of(2026, 11, 18));

    assertEquals("18.11", render("<day:'dd.MM'>", placeholders));
  }

  @Test
  public void durationsAsCustomTypeArgumentKeepTheirArguments() {
    locale.placeholderTypesRegistry()
          .registerType(Skill.class, Skill::name)
          .argument("cooldown", Skill::cooldown);

    Placeholders placeholders = locale.emptyPlaceholders().add("skill", new Skill("Q", Duration.ofSeconds(20)));
    assertEquals("Q: 20 секунд", render("<skill>: <skill:cooldown:long>", placeholders));
  }

  @Test
  public void joinedDurations() {
    List<Duration> parts = Arrays.asList(Duration.ofMinutes(1), Duration.ofSeconds(5));
    String joined = render("<parts:' / ':short>", locale.emptyPlaceholders().add("parts", parts));

    assertTrue(joined, joined.equals("1:00 / 0:05"));
  }

  private static String render(String text, Placeholders placeholders) {
    return PlainTextComponentSerializer.plainText().serialize(locale.miniMessageWrapper().deserialize(text, placeholders));
  }

  record Skill(String name, Duration cooldown) {
  }
}
