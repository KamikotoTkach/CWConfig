package ru.cwcode.tkach.locale.paper.modern;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.Context;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.ArgumentQueue;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import ru.cwcode.tkach.locale.placeholders.CustomPlaceholderType;
import ru.cwcode.tkach.locale.placeholders.CustomTypeRenderer;
import ru.cwcode.tkach.locale.placeholders.PlaceholderTypesRegistry;

import java.util.Locale;

/**
 * {@code <key>} inserts the main value, {@code <key:argument>} a declared argument; the remaining
 * tag arguments go to the inserted value's own type, so {@code <character:level:'#,##0'>} formats
 * the number.
 */
public class TagArgumentsRenderer implements CustomTypeRenderer {
  @Override
  public Object render(String key, Object value, CustomPlaceholderType<?> type, PlaceholderTypesRegistry registry) {
    String name = key.toLowerCase(Locale.ROOT);
    return TagResolver.resolver(name, (arguments, context) -> resolve(name, value, type, registry, arguments, context));
  }

  private static Tag resolve(String name,
                             Object value,
                             CustomPlaceholderType<?> type,
                             PlaceholderTypesRegistry registry,
                             ArgumentQueue arguments,
                             Context context) {
    Object inserted;
    if (arguments.hasNext() && type.hasArgument(arguments.peek().value())) {
      inserted = type.resolveArgument(arguments.pop().value(), value);
    } else {
      inserted = type.resolveValue(value);
    }

    if (registry.convert(name, inserted) instanceof TagResolver resolver) {
      Tag tag = resolver.resolve(name, arguments, context);
      if (tag != null) return tag;
    }
    return Tag.selfClosingInserting(Component.empty());
  }
}
