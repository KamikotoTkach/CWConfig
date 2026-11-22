package ru.cwcode.tkach.config.repository.index;

import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * One entry per index key; when several entries share a key, the first in file order wins. Every build that meets
 * such a key reports it once through the duplicates listener, naming the kept and the ignored source.
 */
public class UniqueIndex<I, E> extends RepositoryIndex<I, E, E> {
  private final @Nullable Function<? super E, String> sourceOf;
  private final @Nullable Consumer<List<IndexDuplicate<I>>> onDuplicates;
  private volatile List<IndexDuplicate<I>> duplicates = List.of();

  public UniqueIndex(Supplier<? extends Collection<E>> entries, Function<? super E, ? extends I> keyOf) {
    this(entries, keyOf, null, null);
  }

  /**
   * @param sourceOf     names where an entry came from (a file); without it entries are named by position, {@code entry #N}
   * @param onDuplicates called after a build that found duplicate keys, once per build
   */
  public UniqueIndex(Supplier<? extends Collection<E>> entries,
                     Function<? super E, ? extends I> keyOf,
                     @Nullable Function<? super E, String> sourceOf,
                     @Nullable Consumer<List<IndexDuplicate<I>>> onDuplicates) {
    super(entries, keyOf);
    this.sourceOf = sourceOf;
    this.onDuplicates = onDuplicates;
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

  /** Duplicate keys found by the current build (builds the index when it is not built yet). */
  public List<IndexDuplicate<I>> duplicates() {
    index();
    return duplicates;
  }

  @Override
  protected Map<I, E> build(Collection<E> entries) {
    Map<I, E> result = new LinkedHashMap<>();
    Map<I, String> sources = new HashMap<>();
    List<IndexDuplicate<I>> found = new ArrayList<>();
    int position = 0;
    for (E entry : entries) {
      position++;
      I key = keyOf.apply(entry);
      if (key == null) continue;

      String source = sourceOf == null ? "entry #" + position : sourceOf.apply(entry);
      if (result.putIfAbsent(key, entry) == null) {
        sources.put(key, source);
      } else {
        found.add(new IndexDuplicate<>(key, sources.get(key), source));
      }
    }

    duplicates = List.copyOf(found);
    if (!found.isEmpty() && onDuplicates != null) onDuplicates.accept(duplicates);
    return Collections.unmodifiableMap(result);
  }
}
