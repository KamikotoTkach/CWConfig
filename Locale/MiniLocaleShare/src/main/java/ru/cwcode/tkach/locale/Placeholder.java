package ru.cwcode.tkach.locale;

import net.kyori.adventure.text.Component;
import ru.cwcode.tkach.locale.placeholders.CustomPlaceholderType;
import ru.cwcode.tkach.locale.platform.MiniLocale;

import java.util.function.Function;

public final class Placeholder {
  
  /**
   * Registers how values of {@code type} appear in messages of every plugin; see
   * {@link ru.cwcode.tkach.locale.placeholders.PlaceholderTypesRegistry#registerType(Class, Function)}.
   */
  public static <T> CustomPlaceholderType<T> registerType(Class<T> type, Function<? super T, ?> value) {
    return MiniLocale.getInstance().placeholderTypesRegistry().registerType(type, value);
  }

  public static Placeholders builder() {
    return MiniLocale.getInstance().emptyPlaceholders();
  }
  
  private Placeholder() {
    throw new RuntimeException();
  }

  public static Placeholders add(String key, String value) {
    return MiniLocale.getInstance().emptyPlaceholders().add(key, value);
  }
  
  public static Placeholders unparsed(String key, String value) {
    return MiniLocale.getInstance().emptyPlaceholders().unparsed(key, value);
  }

  public static Placeholders add(String key, double value) {
    return MiniLocale.getInstance().emptyPlaceholders().add(key, value);
  }

  public static Placeholders add(String key, int value) {
    return MiniLocale.getInstance().emptyPlaceholders().add(key, value);
  }

  public static Placeholders add(String key, float value) {
    return MiniLocale.getInstance().emptyPlaceholders().add(key, value);
  }

  public static Placeholders add(String key, long value) {
    return MiniLocale.getInstance().emptyPlaceholders().add(key, value);
  }

  public static Placeholders add(String key, boolean value) {
    return MiniLocale.getInstance().emptyPlaceholders().add(key, value);
  }

  public static Placeholders add(Object tag) {
    return MiniLocale.getInstance().emptyPlaceholders().add(tag);
  }

  public static Placeholders add(String key, Component value) {
    return MiniLocale.getInstance().emptyPlaceholders().add(key, value);
  }
  
  public static Placeholders add(String key, Message message) {
    return MiniLocale.getInstance().emptyPlaceholders().add(key, message.serialize());
  }
  
  public static Placeholders add(String key, Object value) {
    return MiniLocale.getInstance().emptyPlaceholders().add(key, value);
  }
}
