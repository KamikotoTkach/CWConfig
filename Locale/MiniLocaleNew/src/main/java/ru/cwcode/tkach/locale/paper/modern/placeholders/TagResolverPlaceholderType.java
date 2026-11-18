package ru.cwcode.tkach.locale.paper.modern.placeholders;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import ru.cwcode.tkach.locale.placeholders.PlaceholderType;

/** A ready {@link TagResolver} added via {@code Placeholders.add(Object)} is used as is. */
public class TagResolverPlaceholderType implements PlaceholderType<TagResolver> {
  @Override
  public boolean isSupports(Object value) {
    return value instanceof TagResolver;
  }

  @Override
  public TagResolver convert(String key, Object value) {
    return (TagResolver) value;
  }

  @Override
  public Class<?> valueClass() {
    return TagResolver.class;
  }
}
