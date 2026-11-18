package ru.cwcode.tkach.locale.velocity;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.BeforeClass;
import org.junit.Test;
import ru.cwcode.tkach.locale.Message;
import ru.cwcode.tkach.locale.Placeholders;
import ru.cwcode.tkach.locale.platform.MiniLocale;

import java.util.ArrayList;
import java.util.List;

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

  @Test
  public void collectionExpandsIntoLinesThroughRegistry() {
    assertEquals(List.of("- Ayaka 90", "- Kazuha 1,234"), lines(List.of("- <party> <party:level>")));
  }

  @Test
  public void emptyCollectionDropsLine() {
    Placeholders placeholders = locale.emptyPlaceholders().add("party", List.of());
    assertEquals(List.of("head"), plainLines(List.of("head", "- <party>"), placeholders));
  }

  @Test
  public void collectionJoinsWithSeparator() {
    assertEquals("Ayaka, Kazuha", render("<party:', '>"));
    assertEquals("90 / 1,234", render("<party:' / ':level:'#,##0'>"));
  }

  @Test
  public void declaredArgumentInOneLineJoinsWithComma() {
    assertEquals("Cryo, Anemo", render("<party:element>"));
  }

  @Test
  public void joinInsideMultilineTextStaysOneLine() {
    assertEquals(List.of("Отряд: Ayaka и Kazuha"), lines(List.of("Отряд: <party:' и '>")));
  }

  @Test
  public void stringElementsKeepLegacyCodes() {
    Placeholders placeholders = locale.emptyPlaceholders().add("names", List.of("&cRed"));
    assertEquals(List.of("Red"), plainLines(List.of("<names>"), placeholders));
  }

  @Test
  public void conditionalLines() {
    Placeholders placeholders = locale.emptyPlaceholders().add("locked", false).add("party", List.of());
    assertEquals(List.of("a", "c"), plainLines(List.of("a", "<if:locked>b", "<if:!party>c"), placeholders));
  }

  @Test
  public void conditionMarkerHiddenInOneLineText() {
    assertEquals("x", plain(locale.miniMessageWrapper().deserialize("<if:locked>x", locale.emptyPlaceholders())));
  }

  private static List<String> lines(List<String> text) {
    return plainLines(text, placeholders());
  }

  private static List<String> plainLines(List<String> text, Placeholders placeholders) {
    List<String> result = new ArrayList<>();
    for (Component line : locale.miniMessageWrapper().deserialize(text, placeholders, false)) {
      result.add(plain(line));
    }
    return result;
  }

  private static Placeholders placeholders() {
    Hero rival = new Hero("Kazuha", 1234, "Anemo", null);
    Hero ayaka = new Hero("Ayaka", 90, "Cryo", rival);
    return locale.emptyPlaceholders().add("hero", ayaka).add("party", List.of(ayaka, rival));
  }

  private static String render(String text) {
    return plain(locale.miniMessageWrapper().deserialize(text, placeholders()));
  }

  private static String plain(Component component) {
    return PlainTextComponentSerializer.plainText().serialize(component);
  }

  record Hero(String name, int level, String element, Hero rival) {
  }
}
