package ru.cwcode.tkach.locale.paper.old.placeholders;

import net.kyori.adventure.text.minimessage.Template;
import ru.cwcode.tkach.locale.placeholders.PlaceholderType;
import ru.cwcode.tkach.locale.time.TimeFormatter;

/** MiniMessage 4.1 has no tag arguments: only the default format ("2 ч 15 мин", "через 5 мин"). */
public class TimePlaceholderType implements PlaceholderType<Template> {
  private final Class<?> valueClass;

  public TimePlaceholderType(Class<?> valueClass) {
    this.valueClass = valueClass;
  }

  @Override
  public boolean isSupports(Object value) {
    return valueClass.isInstance(value);
  }

  @Override
  public Template convert(String key, Object value) {
    return Template.of(key.toLowerCase(), TimeFormatter.text(value, null));
  }

  @Override
  public Class<?> valueClass() {
    return valueClass;
  }
}
