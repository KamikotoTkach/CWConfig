package ru.cwcode.tkach.locale.paper.modern.placeholders;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import ru.cwcode.tkach.locale.placeholders.PlaceholderType;
import ru.cwcode.tkach.locale.time.TimeFormatter;

import java.util.Locale;

/** {@code <left>}, {@code <left:long>}, {@code <when:'dd.MM'>} — see {@link TimeFormatter}. */
public class TimePlaceholderType implements PlaceholderType<TagResolver> {
  private final Class<?> valueClass;

  public TimePlaceholderType(Class<?> valueClass) {
    this.valueClass = valueClass;
  }

  @Override
  public boolean isSupports(Object value) {
    return valueClass.isInstance(value);
  }

  @Override
  public TagResolver convert(String key, Object value) {
    return TagResolver.resolver(key.toLowerCase(Locale.ROOT), (arguments, context) -> {
      String argument = arguments.hasNext() ? arguments.pop().value() : null;
      return Tag.selfClosingInserting(Component.text(TimeFormatter.text(value, argument)));
    });
  }

  @Override
  public Class<?> valueClass() {
    return valueClass;
  }
}
