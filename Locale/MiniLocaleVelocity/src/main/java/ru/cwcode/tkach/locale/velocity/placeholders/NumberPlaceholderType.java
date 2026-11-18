package ru.cwcode.tkach.locale.velocity.placeholders;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import ru.cwcode.tkach.locale.Plural;
import ru.cwcode.tkach.locale.placeholders.PlaceholderType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** {@code <count>}, {@code <count:'#,##0'>} and {@code <count:plural:'игрок':'игрока':'игроков'>}. */
public class NumberPlaceholderType implements PlaceholderType<TagResolver> {
  public static final String PLURAL = "plural";

  @Override
  public boolean isSupports(Object value) {
    return value instanceof Number;
  }

  @Override
  public TagResolver convert(String key, Object value) {
    String name = key.toLowerCase(Locale.ROOT);
    Number number = (Number) value;
    TagResolver formatter = Formatter.number(name, number);
    return TagResolver.resolver(name, (arguments, context) -> {
      if (!arguments.hasNext() && number instanceof PlainNumber) {
        return Tag.selfClosingInserting(Component.text(number.toString()));
      }
      if (!arguments.hasNext() || !PLURAL.equals(arguments.peek().value())) {
        return formatter.resolve(name, arguments, context);
      }
      arguments.pop();
      List<String> forms = new ArrayList<>();
      while (arguments.hasNext()) forms.add(arguments.pop().value());
      return Tag.selfClosingInserting(Component.text(Plural.choose(number, forms)));
    });
  }

  @Override
  public Class<?> valueClass() {
    return Number.class;
  }
}
