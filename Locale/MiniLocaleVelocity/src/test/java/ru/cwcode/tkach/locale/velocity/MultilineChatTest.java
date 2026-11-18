package ru.cwcode.tkach.locale.velocity;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.BeforeClass;
import org.junit.Test;
import ru.cwcode.tkach.locale.Placeholders;
import ru.cwcode.tkach.locale.platform.MiniLocale;

import java.util.List;

import static org.junit.Assert.assertEquals;

public class MultilineChatTest {
  private static MiniLocaleVelocity locale;

  @BeforeClass
  public static void setUp() {
    locale = new MiniLocaleVelocity(null);
    MiniLocale.setInstance(locale);
  }

  @Test
  public void conditionalLinesAreDroppedInChat() {
    String text = "Мир <world>\n<if:locked>Закрыто\n<if:!locked>Открыто";
    Placeholders placeholders = locale.emptyPlaceholders().add("world", "Ли Юэ").add("locked", false);

    assertEquals("Мир Ли Юэ\nОткрыто", render(text, placeholders));
  }

  @Test
  public void collectionsExpandIntoLinesInChat() {
    String text = "Игроки:\n - <players>\nВсего: <count>";
    Placeholders placeholders = locale.emptyPlaceholders().add("players", List.of("Алиса", "Боб")).add("count", 2);

    assertEquals("Игроки:\n - Алиса\n - Боб\nВсего: 2", render(text, placeholders));
  }

  @Test
  public void plainMultilineTextKeepsStyleAcrossLines() {
    Component component = locale.miniMessageWrapper().deserialize("<red>Первая\nвторая", locale.emptyPlaceholders().add("x", 1));

    assertEquals("Первая\nвторая", PlainTextComponentSerializer.plainText().serialize(component));
    assertEquals(NamedTextColor.RED, component.children().isEmpty() ? component.color() : component.children().get(0).color());
  }

  private static String render(String text, Placeholders placeholders) {
    return PlainTextComponentSerializer.plainText().serialize(locale.miniMessageWrapper().deserialize(text, placeholders));
  }
}
