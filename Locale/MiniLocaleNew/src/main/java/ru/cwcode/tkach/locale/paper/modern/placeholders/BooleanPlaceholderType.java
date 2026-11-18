package ru.cwcode.tkach.locale.paper.modern.placeholders;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import ru.cwcode.tkach.locale.placeholders.PlaceholderType;

import java.util.Locale;

/** {@code <flag:'да':'нет'>}; a bare {@code <flag>} prints {@code true}/{@code false}. */
public class BooleanPlaceholderType implements PlaceholderType<TagResolver> {
  @Override
  public boolean isSupports(Object value) {
    return value instanceof Boolean;
  }

  @Override
  public TagResolver convert(String key, Object value) {
    String name = key.toLowerCase(Locale.ROOT);
    TagResolver choice = Formatter.booleanChoice(name, (Boolean) value);
    return TagResolver.resolver(name, (arguments, context) -> {
      if (!arguments.hasNext()) return Tag.selfClosingInserting(Component.text(String.valueOf(value)));
      return choice.resolve(name, arguments, context);
    });
  }

  @Override
  public Class<?> valueClass() {
    return Boolean.class;
  }
}
