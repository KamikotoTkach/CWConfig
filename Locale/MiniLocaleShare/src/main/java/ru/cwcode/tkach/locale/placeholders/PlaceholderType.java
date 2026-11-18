package ru.cwcode.tkach.locale.placeholders;

public interface PlaceholderType<T> {
  boolean isSupports(Object value);

  T convert(String key, Object value);

  /**
   * The class this type handles. When several types support a value, the one with the most
   * specific class wins, so a type registered for a subclass beats a built-in one.
   */
  default Class<?> valueClass() {
    return Object.class;
  }
}
