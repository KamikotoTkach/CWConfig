package ru.cwcode.tkach.config.base;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/** Library-internal operations on config instances used by the config manager on every load. */
public final class ConfigInstances {
  private ConfigInstances() {
  }

  /**
   * Moves the state of a freshly read instance into the installed one, so references held elsewhere
   * stay valid after a reload. Copies every instance field declared below {@link Config}, transient
   * ones included (caches start over like in a new object); {@link Derived} holders stay and are reset.
   *
   * @throws ReflectiveOperationException or a runtime access error when a field cannot be copied;
   *                                      the target is left untouched in that case
   */
  public static <C extends Config<C>> void copyState(C fresh, C target) throws ReflectiveOperationException {
    if (fresh.getClass() != target.getClass()) {
      throw new IllegalArgumentException(fresh.getClass() + " is not " + target.getClass());
    }

    List<Field> fields = new ArrayList<>();
    for (Class<?> type = target.getClass(); type != Config.class && type != null; type = type.getSuperclass()) {
      for (Field field : type.getDeclaredFields()) {
        if (Modifier.isStatic(field.getModifiers()) || Derived.class.isAssignableFrom(field.getType())) continue;
        field.setAccessible(true);
        fields.add(field);
      }
    }

    Object[] values = new Object[fields.size()];
    for (int i = 0; i < fields.size(); i++) {
      values[i] = fields.get(i).get(fresh);
    }
    for (int i = 0; i < fields.size(); i++) {
      fields.get(i).set(target, values[i]);
    }
  }

  public static void resetDerived(Config<?> config) {
    config.derivedValues.forEach(Derived::reset);
  }

  /** Computes {@link Derived#eager() eager} values, adding a problem line for each one that fails. */
  public static void computeEager(Config<?> config, List<String> problems) {
    for (Derived<?> derived : config.derivedValues) {
      if (!derived.isEager()) continue;
      try {
        derived.get();
      } catch (RuntimeException e) {
        problems.add("derived value failed: " + e);
      }
    }
  }
}
