package ru.cwcode.tkach.locale.paper.modern;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.minimessage.Context;
import net.kyori.adventure.text.minimessage.tag.Inserting;
import net.kyori.adventure.text.minimessage.tag.PreProcess;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.ArgumentQueue;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import ru.cwcode.tkach.locale.Utils;
import ru.cwcode.tkach.locale.placeholders.CustomPlaceholderType;
import ru.cwcode.tkach.locale.placeholders.CustomTypeRenderer;
import ru.cwcode.tkach.locale.placeholders.PlaceholderTypesRegistry;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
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

  /**
   * {@code <key:', '>} joins the elements with the separator; the first argument may instead be a
   * declared element argument ({@code <heroes:level>} joins levels with ", "), and the arguments after
   * the separator go to every element ({@code <heroes:', ':level>}). A bare {@code <key>} is not
   * handled here: multiline text expands it into lines, elsewhere it stays as text.
   */
  @Override
  public Object renderCollection(String key, Collection<?> values, PlaceholderTypesRegistry registry) {
    String name = key.toLowerCase(Locale.ROOT);
    List<Object> elements = new ArrayList<>(values);
    return TagResolver.resolver(name, (arguments, context) -> join(name, elements, registry, arguments, context));
  }

  private static Tag join(String name,
                          List<Object> elements,
                          PlaceholderTypesRegistry registry,
                          ArgumentQueue arguments,
                          Context context) {
    if (!arguments.hasNext()) return null;

    CustomPlaceholderType<?> elementType = Utils.elementType(elements);
    Component separator = Component.text(", ");
    int consumed = 0;
    if (elementType == null || !elementType.hasArgument(arguments.peek().value())) {
      separator = context.deserialize(arguments.pop().value());
      consumed = 1;
    }

    TextComponent.Builder joined = Component.text();
    for (int i = 0; i < elements.size(); i++) {
      if (i > 0) joined.append(separator);

      arguments.reset();
      for (int skip = 0; skip < consumed; skip++) arguments.pop();
      joined.append(insert(name, Utils.elementValue(elements.get(i)), registry, arguments, context));
    }
    return Tag.selfClosingInserting(joined.build());
  }

  private static Component insert(String name, Object element, PlaceholderTypesRegistry registry, ArgumentQueue arguments, Context context) {
    if (!(registry.convert(name, element) instanceof TagResolver resolver)) return Component.empty();

    Tag tag = resolver.resolve(name, arguments, context);
    if (tag instanceof Inserting inserting) return inserting.value();
    if (tag instanceof PreProcess preProcess) return context.deserialize(preProcess.value());
    return Component.empty();
  }
}
