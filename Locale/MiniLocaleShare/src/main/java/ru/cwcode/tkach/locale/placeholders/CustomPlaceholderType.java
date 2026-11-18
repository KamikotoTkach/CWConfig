package ru.cwcode.tkach.locale.placeholders;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * A placeholder type declared by a function: {@code <key>} inserts {@link #resolveValue}, and
 * {@code <key:argument>} inserts the value of a declared {@link #argument}. Functions may return a
 * string (parsed as MiniMessage), a {@code Component}, a {@code Message}, a number or any other
 * value with a registered type; the remaining tag arguments go to that value's type
 * ({@code <character:level:'#,##0'>}).
 */
public final class CustomPlaceholderType<T> implements PlaceholderType<Object> {
  private static final Logger LOG = Logger.getLogger("MiniLocale");

  private final Class<T> type;
  private final Function<? super T, ?> value;
  private final Map<String, Function<? super T, ?>> arguments = new ConcurrentHashMap<>();
  private final PlaceholderTypesRegistry registry;

  CustomPlaceholderType(Class<T> type, Function<? super T, ?> value, PlaceholderTypesRegistry registry) {
    this.type = type;
    this.value = value;
    this.registry = registry;
  }

  /** Declares {@code <key:name>}; argument names are case-insensitive. */
  public CustomPlaceholderType<T> argument(String name, Function<? super T, ?> argumentValue) {
    arguments.put(name.toLowerCase(Locale.ROOT), argumentValue);
    return this;
  }

  public boolean hasArgument(String name) {
    return name != null && arguments.containsKey(name.toLowerCase(Locale.ROOT));
  }

  public Set<String> argumentNames() {
    return Collections.unmodifiableSet(arguments.keySet());
  }

  public Object resolveValue(Object instance) {
    return apply(value, instance, "value");
  }

  /** The declared argument's value; call only when {@link #hasArgument} is true. */
  public Object resolveArgument(String name, Object instance) {
    return apply(arguments.get(name.toLowerCase(Locale.ROOT)), instance, name);
  }

  @Override
  public boolean isSupports(Object candidate) {
    return type.isInstance(candidate);
  }

  @Override
  public Class<?> valueClass() {
    return type;
  }

  @Override
  public Object convert(String key, Object instance) {
    return registry.customTypeRenderer().render(key, instance, this, registry);
  }

  private Object apply(Function<? super T, ?> function, Object instance, String what) {
    try {
      return function.apply(type.cast(instance));
    } catch (RuntimeException e) {
      LOG.log(Level.WARNING, "Placeholder type " + type.getName() + " failed on " + what, e);
      return "";
    }
  }
}
