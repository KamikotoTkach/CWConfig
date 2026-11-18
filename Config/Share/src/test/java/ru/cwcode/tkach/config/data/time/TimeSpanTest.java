package ru.cwcode.tkach.config.data.time;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.Test;
import ru.cwcode.tkach.config.jackson.ConfigMappers;
import ru.cwcode.tkach.config.locale.TimeFormatConfig;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

public class TimeSpanTest {
  private final ObjectMapper mapper = ConfigMappers.yaml();

  @Test
  public void parsesUnitsAndCombinations() {
    assertEquals(30_000, TimeSpan.parse("30s").millis());
    assertEquals(5 * 60_000, TimeSpan.parse("5m").millis());
    assertEquals(2 * 3_600_000, TimeSpan.parse("2H").millis());
    assertEquals(86_400_000, TimeSpan.parse("1d").millis());
    assertEquals(500, TimeSpan.parse("10t").millis());
    assertEquals(250, TimeSpan.parse("250ms").millis());
    assertEquals(5_400_000, TimeSpan.parse("1h 30m").millis());
    assertEquals(5_400_000, TimeSpan.parse("1h30m").millis());
    assertEquals(3_600_000 + 1_000 + 50, TimeSpan.parse(" 1h  1s 1t ").millis());
  }

  @Test
  public void bareNumberIsSeconds() {
    assertEquals(Duration.ofSeconds(45), TimeSpan.parse("45").toDuration());
  }

  @Test
  public void conversions() {
    TimeSpan span = TimeSpan.parse("1m 30s 10t");
    assertEquals(90_500, span.millis());
    assertEquals(1_810, span.ticks());
    assertEquals(90, span.seconds());
    assertEquals(TimeSpan.ofTicks(20), TimeSpan.ofSeconds(1));
  }

  @Test
  public void rejectsGarbage() {
    for (String bad : new String[]{"", "  ", "s", "10x", "1h foo", "foo 1h", "-5s", "1.5s", "1h,30m"}) {
      try {
        TimeSpan.parse(bad);
        fail("Parsed '" + bad + "'");
      } catch (IllegalArgumentException expected) {
        // ok
      }
    }
  }

  @Test
  public void valuesMadeInCodeUseCanonicalForm() {
    assertEquals("1h 30m", TimeSpan.ofMinutes(90).text());
    assertEquals("1s 500ms", TimeSpan.ofTicks(30).text());
    assertEquals("0s", TimeSpan.ofMillis(0).text());
    assertEquals("1d 2h", TimeSpan.ofHours(26).text());
  }

  @Test
  public void yamlKeepsTextAsWritten() throws Exception {
    Holder holder = mapper.readValue("cooldown: 90m\nretry: 30\npoll: 10t\n", Holder.class);

    assertEquals(5_400_000, holder.cooldown.millis());
    assertEquals(30_000, holder.retry.millis());
    assertEquals(10, holder.poll.ticks());

    String written = mapper.writeValueAsString(holder);
    assertTrue(written, written.contains("cooldown: \"90m\"") || written.contains("cooldown: 90m"));
    assertTrue(written, written.contains("retry: 30"));
    assertFalse(written, written.contains("retry: \"30\""));
    assertTrue(written, written.contains("10t"));
    assertEquals(holder.cooldown, mapper.readValue(written, Holder.class).cooldown);
  }

  @Test
  public void badYamlValueIsLoadError() {
    try {
      mapper.readValue("cooldown: 5 minutes\n", Holder.class);
      fail();
    } catch (Exception e) {
      assertTrue(e.getClass().getName(), e instanceof JsonMappingException);
      assertTrue(e.getMessage(), e.getMessage().contains("1h 30m"));
    }
  }

  @Test
  public void timeFormatConfigIsFlatAndValidated() throws Exception {
    TimeFormatConfig config = mapper.readValue("units: 3\nhours:\n  abbreviation: h\n  forms: [hour, hours]\n"
                                               + "minutes:\n  forms: []\n", TimeFormatConfig.class);

    assertEquals(3, config.getFormat().getUnits());
    assertEquals("h", config.getFormat().getHours().getAbbreviation());
    assertEquals("сек", config.getFormat().getSeconds().getAbbreviation());

    List<String> problems = new ArrayList<>();
    config.validate(problems);
    assertEquals(problems.toString(), 1, problems.size());
    assertTrue(problems.get(0).startsWith("minutes"));

    String written = mapper.writeValueAsString(config);
    assertTrue(written, written.contains("datePattern:"));
    assertFalse(written, written.contains("format:"));
  }

  static class Holder {
    TimeSpan cooldown;
    TimeSpan retry;
    TimeSpan poll;
  }
}
