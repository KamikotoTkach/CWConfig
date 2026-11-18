package ru.cwcode.tkach.config.base;

import com.fasterxml.jackson.annotation.JsonIgnoreType;

import java.util.function.Supplier;

/**
 * A value computed from config fields on first use and dropped on every load, before
 * {@link Config#onLoad()}. Create with {@link Config#derived(Supplier)} as a {@code final transient}
 * field initializer; replaces the "transient field + null check + reset in onLoad" pattern.
 */
@JsonIgnoreType
public final class Derived<T> {
  private static final Object UNSET = new Object();

  private final Supplier<? extends T> compute;
  private volatile Object value = UNSET;
  private boolean eager;

  Derived(Supplier<? extends T> compute) {
    this.compute = compute;
  }

  /** Computes the value right after every load, so an error shows up as a load problem, not on first use. */
  public Derived<T> eager() {
    eager = true;
    return this;
  }

  @SuppressWarnings("unchecked")
  public T get() {
    Object current = value;
    if (current != UNSET) return (T) current;

    synchronized (this) {
      if (value == UNSET) value = compute.get();
      return (T) value;
    }
  }

  void reset() {
    value = UNSET;
  }

  boolean isEager() {
    return eager;
  }
}
