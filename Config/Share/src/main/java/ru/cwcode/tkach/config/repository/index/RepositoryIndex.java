package ru.cwcode.tkach.config.repository.index;

import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * A secondary lookup over repository entries, built on first use and dropped whenever the repository
 * changes through its own methods. Entries with a {@code null} index key are left out.
 */
public abstract class RepositoryIndex<I, E, V> {
  protected final Function<? super E, ? extends I> keyOf;
  private final Supplier<? extends Collection<E>> entries;
  private volatile Map<I, V> built;

  protected RepositoryIndex(Supplier<? extends Collection<E>> entries, Function<? super E, ? extends I> keyOf) {
    this.entries = entries;
    this.keyOf = keyOf;
  }

  public void invalidate() {
    built = null;
  }

  protected Map<I, V> index() {
    Map<I, V> current = built;
    if (current == null) {
      current = build(entries.get());
      built = current;
    }
    return current;
  }

  protected abstract Map<I, V> build(Collection<E> entries);
}
