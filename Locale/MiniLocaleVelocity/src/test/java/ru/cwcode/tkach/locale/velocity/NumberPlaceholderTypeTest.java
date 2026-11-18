package ru.cwcode.tkach.locale.velocity;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.BeforeClass;
import org.junit.Test;
import ru.cwcode.tkach.locale.Placeholders;
import ru.cwcode.tkach.locale.platform.MiniLocale;

import static org.junit.Assert.assertEquals;

public class NumberPlaceholderTypeTest {
  private static final String PLAYERS = "<count> <count:plural:'игрок':'игрока':'игроков'>";
  private static MiniLocaleVelocity locale;

  @BeforeClass
  public static void setUp() {
    locale = new MiniLocaleVelocity(null);
    MiniLocale.setInstance(locale);
  }

  @Test
  public void pluralFollowsRussianRules() {
    assertEquals("1 игрок", players(1));
    assertEquals("3 игрока", players(3));
    assertEquals("5 игроков", players(5));
    assertEquals("11 игроков", players(11));
    assertEquals("21 игрок", players(21));
    assertEquals("104 игрока", players(104));
  }

  @Test
  public void pluralWithTwoFormsAndFractions() {
    assertEquals("hours", render("<n:plural:'hour':'hours'>", 2));
    assertEquals("hour", render("<n:plural:'hour':'hours'>", 1L));
    assertEquals("часа", render("<n:plural:'час':'часа':'часов'>", 1.5));
    assertEquals("часов", render("<n:plural:'час':'часа':'часов'>", 5.0));
  }

  @Test
  public void formatPatternStillWorks() {
    assertEquals("12,345", render("<n:'#,##0'>", 12345));
    assertEquals("7", render("<n>", 7));
    assertEquals("12345", render("<n:'ru-RU':'#,##0'>", 12345).replaceAll("[\\s\\u00a0\\u202f]", ""));
  }

  @Test
  public void primitivesStayTypedOnTheProxy() {
    Placeholders placeholders = locale.emptyPlaceholders().add("count", 5).add("big", 12345L).add("ratio", 1.5);
    String rendered = PlainTextComponentSerializer.plainText().serialize(locale.miniMessageWrapper().deserialize(
      "<count> <count:plural:'игрок':'игрока':'игроков'> <big> <big:'#,##0'> <ratio>", placeholders));

    assertEquals("5 игроков 12345 12,345 1.5", rendered);
  }

  @Test
  public void booleanChoiceAsDocumented() {
    Placeholders placeholders = locale.emptyPlaceholders().add("flag", true);
    String rendered = PlainTextComponentSerializer.plainText().serialize(locale.miniMessageWrapper().deserialize("<flag:'<green>да':'<red>нет'> <flag>", placeholders));

    assertEquals("да true", rendered);
  }

  private static String players(int count) {
    return render(PLAYERS, "count", count);
  }

  private static String render(String text, Number value) {
    return render(text, "n", value);
  }

  private static String render(String text, String key, Number value) {
    Placeholders placeholders = locale.emptyPlaceholders().add(key, value);
    return PlainTextComponentSerializer.plainText().serialize(locale.miniMessageWrapper().deserialize(text, placeholders));
  }
}
