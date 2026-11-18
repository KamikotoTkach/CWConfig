package ru.cwcode.tkach.config.repository.index;

import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;

/** All entries sharing an index key, in file order; an unknown key gives an empty list. */
public class GroupIndex<I, E> extends RepositoryIndex<I, E, List<E>> {
  public GroupIndex(Supplier<? extends Collection<E>> entries, Function<? super E, ? extends I> keyOf) {
    super(entries, keyOf);
  }

  public List<E> get(I key) {
    return index().getOrDefault(key, List.of());
  }

  public boolean contains(I key) {
    return index().containsKey(key);
  }

  public Set<I> keys() {
    return index().keySet();
  }

  @Override
  protected Map<I, List<E>> build(Collection<E> entries) {
    Map<I, List<E>> groups = new LinkedHashMap<>();
    for (E entry : entries) {
      I key = keyOf.apply(entry);
      if (key != null) groups.computeIfAbsent(key, ignored -> new ArrayList<>()).add(entry);
    }
    groups.replaceAll((key, group) -> List.copyOf(group));
    return Collections.unmodifiableMap(groups);
  }
}
