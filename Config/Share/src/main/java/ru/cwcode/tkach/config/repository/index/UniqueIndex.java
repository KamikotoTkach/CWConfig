package ru.cwcode.tkach.config.repository.index;

import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;

/** One entry per index key; when several entries share a key, the first in file order wins. */
public class UniqueIndex<I, E> extends RepositoryIndex<I, E, E> {
  public UniqueIndex(Supplier<? extends Collection<E>> entries, Function<? super E, ? extends I> keyOf) {
    super(entries, keyOf);
  }

  public @Nullable E getOrNull(I key) {
    return index().get(key);
  }

  public Optional<E> get(I key) {
    return Optional.ofNullable(getOrNull(key));
  }

  public boolean contains(I key) {
    return index().containsKey(key);
  }

  public Set<I> keys() {
    return index().keySet();
  }

  @Override
  protected Map<I, E> build(Collection<E> entries) {
    Map<I, E> result = new LinkedHashMap<>();
    for (E entry : entries) {
      I key = keyOf.apply(entry);
      if (key != null) result.putIfAbsent(key, entry);
    }
    return Collections.unmodifiableMap(result);
  }
}
