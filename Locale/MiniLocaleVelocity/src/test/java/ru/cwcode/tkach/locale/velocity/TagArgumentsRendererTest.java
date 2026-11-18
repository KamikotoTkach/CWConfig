package ru.cwcode.tkach.locale.velocity;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.BeforeClass;
import org.junit.Test;
import ru.cwcode.tkach.locale.Message;
import ru.cwcode.tkach.locale.Placeholders;
import ru.cwcode.tkach.locale.platform.MiniLocale;

import static org.junit.Assert.assertEquals;

public class TagArgumentsRendererTest {
  private static MiniLocaleVelocity locale;

  @BeforeClass
  public static void setUp() {
    java.util.Locale.setDefault(java.util.Locale.US);
    locale = new MiniLocaleVelocity(null);
    MiniLocale.setInstance(locale);

    locale.placeholderTypesRegistry()
          .registerType(Hero.class, hero -> "<gold>" + hero.name())
          .argument("level", Hero::level)
          .argument("element", hero -> Component.text(hero.element()))
          .argument("title", hero -> new Message("<b>" + hero.name() + " the brave"))
          .argument("rival", Hero::rival);
  }

  @Test
  public void mainValue() {
    assertEquals("Ayaka", render("<hero>"));
  }

  @Test
  public void argumentValues() {
    assertEquals("90 Cryo", render("<hero:level> <hero:element>"));
  }

  @Test
  public void remainingArgumentsGoToValueType() {
    assertEquals("1,234", render("<hero:rival:level:'#,##0'>"));
  }

  @Test
  public void messageResultIsParsed() {
    assertEquals("Ayaka the brave", render("<hero:title>"));
  }

  @Test
  public void unknownArgumentStaysVisibleAsTypo() {
    assertEquals("<hero:nonsense>", render("<hero:nonsense>"));
  }

  @Test
  public void readyTagResolverIsUsedAsIs() {
    Placeholders placeholders = locale.emptyPlaceholders().add(TagResolver.resolver("custom", net.kyori.adventure.text.minimessage.tag.Tag.selfClosingInserting(Component.text("ok"))));

    assertEquals("ok", plain(locale.miniMessageWrapper().deserialize("<custom>", placeholders)));
  }

  private static String render(String text) {
    Hero rival = new Hero("Kazuha", 1234, "Anemo", null);
    Placeholders placeholders = locale.emptyPlaceholders().add("hero", new Hero("Ayaka", 90, "Cryo", rival));
    return plain(locale.miniMessageWrapper().deserialize(text, placeholders));
  }

  private static String plain(Component component) {
    return PlainTextComponentSerializer.plainText().serialize(component);
  }

  record Hero(String name, int level, String element, Hero rival) {
  }
}
