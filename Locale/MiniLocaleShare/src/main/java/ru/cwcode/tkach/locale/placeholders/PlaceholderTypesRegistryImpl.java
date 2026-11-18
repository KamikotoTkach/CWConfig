package ru.cwcode.tkach.locale.placeholders;

import org.jetbrains.annotations.Nullable;
import ru.cwcode.tkach.locale.Message;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import java.util.logging.Logger;

public class PlaceholderTypesRegistryImpl implements PlaceholderTypesRegistry {
  private static final Logger LOG = Logger.getLogger("MiniLocale");

  final List<PlaceholderType<?>> registeredTypes = new CopyOnWriteArrayList<>();
  final Map<Class<?>, PlaceholderType<?>> placeholderTypeByClassCache = new ConcurrentHashMap<>();
  private final Set<Class<?>> reportedUnknownClasses = ConcurrentHashMap.newKeySet();
  private final CustomTypeRenderer customTypeRenderer;

  public PlaceholderTypesRegistryImpl() {
    this(CustomTypeRenderer.MAIN_VALUE_ONLY);
  }

  public PlaceholderTypesRegistryImpl(CustomTypeRenderer customTypeRenderer) {
    this.customTypeRenderer = customTypeRenderer;
  }

  @Override
  public void registerType(PlaceholderType<?> type) {
    registeredTypes.add(type);
    placeholderTypeByClassCache.clear();
  }

  @Override
  public <T> CustomPlaceholderType<T> registerType(Class<T> type, Function<? super T, ?> value) {
    CustomPlaceholderType<T> placeholderType = new CustomPlaceholderType<>(type, value, this);
    registerType(placeholderType);
    return placeholderType;
  }

  /**
   * The supporting type with the most specific {@link PlaceholderType#valueClass}; for the same class
   * the later registration wins, unrelated classes keep registration order.
   */
  @Override
  public @Nullable PlaceholderType<?> findMatchingType(Object value) {
    PlaceholderType<?> cached = placeholderTypeByClassCache.get(value.getClass());
    if (cached != null) return cached;

    PlaceholderType<?> best = null;
    for (PlaceholderType<?> registeredType : registeredTypes) {
      if (!registeredType.isSupports(value)) continue;

      if (best == null || best.valueClass().isAssignableFrom(registeredType.valueClass())) {
        best = registeredType;
      }
    }

    if (best != null) placeholderTypeByClassCache.put(value.getClass(), best);
    return best;
  }

  @Override
  public Object[] convert(Map<String, Object> rawPlaceholders) {
    List<Object> parsed = new ArrayList<>(rawPlaceholders.size());

    for (Map.Entry<String, Object> entry : rawPlaceholders.entrySet()) {
      Object converted = entry.getValue() instanceof Collection<?>
                         ? customTypeRenderer.renderCollection(entry.getKey(), (Collection<?>) entry.getValue(), this)
                         : convert(entry.getKey(), entry.getValue());
      if (converted != null) parsed.add(converted);
    }

    return parsed.toArray();
  }

  /** Unknown types are inserted as {@code String.valueOf}, warning once per class. */
  @Override
  public Object convert(String key, Object value) {
    if (value == null) value = "";
    if (value instanceof Message) value = ((Message) value).serialize();

    PlaceholderType<?> placeholderType = findMatchingType(value);
    if (placeholderType == null) {
      if (reportedUnknownClasses.add(value.getClass())) {
        LOG.warning(String.format("No placeholder type for %s (placeholder %s), inserting it as text",
                                  value.getClass().getName(), key));
      }
      value = String.valueOf(value);
      placeholderType = findMatchingType(value);
      if (placeholderType == null) return null;
    }

    return placeholderType.convert(key, value);
  }

  @Override
  public CustomTypeRenderer customTypeRenderer() {
    return customTypeRenderer;
  }
}
