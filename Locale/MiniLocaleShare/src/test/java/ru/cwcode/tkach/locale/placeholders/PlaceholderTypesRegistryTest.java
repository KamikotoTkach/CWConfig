package ru.cwcode.tkach.locale.placeholders;

import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.Assert.*;

public class PlaceholderTypesRegistryTest {
  @Test
  public void mostSpecificClassWinsOverEarlierBuiltIn() {
    PlaceholderTypesRegistryImpl registry = registry();
    registry.registerType(StringBuilder.class, builder -> "builder " + builder);

    assertEquals("s:builder x", registry.convert("h", new StringBuilder("x")));
    assertEquals("s:plain", registry.convert("h", "plain"));
  }

  @Test
  public void laterRegistrationWinsForSameClass() {
    PlaceholderTypesRegistryImpl registry = registry();
    registry.registerType(Hero.class, hero -> "first");
    registry.registerType(Hero.class, hero -> "second");

    assertEquals("s:second", registry.convert("h", new Hero("x")));
  }

  @Test
  public void registrationAfterLookupDropsCache() {
    PlaceholderTypesRegistryImpl registry = registry();
    assertEquals("s:Hero[x]", registry.convert("h", new Hero("x")));

    registry.registerType(Hero.class, hero -> hero.name);

    assertEquals("s:x", registry.convert("h", new Hero("x")));
  }

  @Test
  public void unknownTypeIsInsertedAsText() {
    assertEquals("s:Hero[Klee]", registry().convert("h", new Hero("Klee")));
  }

  @Test
  public void nullBecomesEmptyString() {
    assertEquals("s:", registry().convert("h", null));
  }

  @Test
  public void mainValueOnlyRendererIgnoresArguments() {
    PlaceholderTypesRegistryImpl registry = registry();
    CustomPlaceholderType<Hero> type = registry.registerType(Hero.class, hero -> hero.name)
                                               .argument("Level", hero -> 90);

    assertTrue(type.hasArgument("level"));
    assertEquals("s:Ayaka", registry.convert("h", new Hero("Ayaka")));
  }

  @Test
  public void failingFunctionInsertsEmptyString() {
    PlaceholderTypesRegistryImpl registry = registry();
    registry.registerType(Hero.class, hero -> {
      throw new IllegalStateException("boom");
    });

    assertEquals("s:", registry.convert("h", new Hero("x")));
  }

  @Test
  public void collectionsAreLeftToMultilineHandling() {
    Map<String, Object> raw = new LinkedHashMap<>();
    raw.put("a", "1");
    raw.put("list", java.util.Collections.singletonList("x"));

    assertArrayEquals(new Object[]{"s:1"}, registry().convert(raw));
  }

  /** Built-ins of a platform, modelled by one text type registered first. */
  private static PlaceholderTypesRegistryImpl registry() {
    PlaceholderTypesRegistryImpl registry = new PlaceholderTypesRegistryImpl();
    registry.registerType(new PlaceholderType<String>() {
      @Override
      public boolean isSupports(Object value) {
        return value instanceof CharSequence;
      }

      @Override
      public String convert(String key, Object value) {
        return "s:" + value;
      }

      @Override
      public Class<?> valueClass() {
        return CharSequence.class;
      }
    });
    return registry;
  }

  static final class Hero {
    final String name;

    Hero(String name) {
      this.name = name;
    }

    @Override
    public String toString() {
      return "Hero[" + name + "]";
    }
  }
}
