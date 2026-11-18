package ru.cwcode.tkach.locale.placeholders;

/**
 * Turns a value of a {@link CustomPlaceholderType} into the platform's placeholder object. Platforms
 * with modern MiniMessage resolve tag arguments ({@code <character:level>}); the default one
 * inserts only the main value.
 */
public interface CustomTypeRenderer {
  CustomTypeRenderer MAIN_VALUE_ONLY = (key, value, type, registry) -> registry.convert(key, type.resolveValue(value));

  Object render(String key, Object value, CustomPlaceholderType<?> type, PlaceholderTypesRegistry registry);
}
