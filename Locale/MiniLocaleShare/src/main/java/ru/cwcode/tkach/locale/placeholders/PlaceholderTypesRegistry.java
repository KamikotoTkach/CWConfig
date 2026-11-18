package ru.cwcode.tkach.locale.placeholders;

import java.util.Map;
import java.util.function.Function;

public interface PlaceholderTypesRegistry {
  void registerType(PlaceholderType<?> type);

  /**
   * Registers how values of {@code type} appear in messages of every plugin:
   * {@code registerType(Character.class, Character::getDisplayName).argument("level", Character::getLevel)}.
   * The function returns a string, {@code Component}, {@code Message} or any value with a type.
   */
  <T> CustomPlaceholderType<T> registerType(Class<T> type, Function<? super T, ?> value);

  PlaceholderType<?> findMatchingType(Object value);

  Object[] convert(Map<String, Object> rawPlaceholders);

  /** The platform placeholder for one value; {@code null} becomes an empty string. */
  Object convert(String key, Object value);

  CustomTypeRenderer customTypeRenderer();
}
