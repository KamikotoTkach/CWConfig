package ru.cwcode.tkach.config.repository.yml;

import com.fasterxml.jackson.annotation.JsonGetter;
import com.fasterxml.jackson.annotation.JsonSetter;
import org.jetbrains.annotations.Nullable;
import ru.cwcode.tkach.config.annotation.Reloadable;
import ru.cwcode.tkach.config.jackson.yaml.YmlConfig;
import ru.cwcode.tkach.config.repository.Repository;
import ru.cwcode.tkach.config.repository.RepositoryEntry;
import ru.cwcode.tkach.config.repository.index.GroupIndex;
import ru.cwcode.tkach.config.repository.index.IndexDuplicate;
import ru.cwcode.tkach.config.repository.index.RepositoryIndex;
import ru.cwcode.tkach.config.repository.index.UniqueIndex;

import java.util.*;
import java.util.function.Function;

import static ru.cwcode.tkach.config.server.ServerPlatform.l10n;

public class YmlRepository<K, E extends RepositoryEntry<K>> extends YmlConfig implements Repository<K, E>, Reloadable {
  LinkedHashMap<K, E> entries = new LinkedHashMap<>();
  private transient List<K> duplicateKeys = new ArrayList<>(1);
  private final transient Map<K, E> view = Collections.unmodifiableMap(entries);
  private final transient List<RepositoryIndex<?, E, ?>> indexes = new ArrayList<>(1);
  
  /** A read-only live view, not a copy. */
  public Map<K, E> map() {
    return view;
  }
  
  /** Declare as a field initializer: {@code final transient UniqueIndex<String, Quest> byName = uniqueIndex(Quest::getName);} */
  protected <I> UniqueIndex<I, E> uniqueIndex(Function<? super E, ? extends I> keyOf) {
    return register(new UniqueIndex<>(this::list, keyOf, null, this::warnDuplicateIndexKeys));
  }

  private void warnDuplicateIndexKeys(List<? extends IndexDuplicate<?>> duplicates) {
    if (manager == null) return;
    manager.platform().warning(IndexDuplicate.warning("repository.index.duplicate", name(), duplicates));
  }
  
  protected <I> GroupIndex<I, E> groupIndex(Function<? super E, ? extends I> keyOf) {
    return register(new GroupIndex<>(this::list, keyOf));
  }
  
  /** Call after changing an indexed field of an entry in place; the repository's own methods do it themselves. */
  public void invalidateIndexes() {
    indexes.forEach(RepositoryIndex::invalidate);
  }
  
  private <T extends RepositoryIndex<?, E, ?>> T register(T index) {
    indexes.add(index);
    return index;
  }
  
  @Override
  public @Nullable E getOrNull(K key) {
    return entries.get(key);
  }
  
  @Override
  public boolean put(K key, E entry) {
    boolean replaced = entries.put(key, entry) != null;
    invalidateIndexes();
    return replaced;
  }
  
  @Override
  public boolean remove(K key) {
    boolean removed = entries.remove(key) != null;
    if (removed) invalidateIndexes();
    return removed;
  }
  
  @Override
  public Collection<E> list() {
    return entries.values();
  }
  
  @Override
  public Set<K> keys() {
    return entries.keySet();
  }
  
  @Override
  public E computeIfAbsent(K key, Function<? super K, ? extends E> mappingFunction) {
    int size = entries.size();
    E entry = entries.computeIfAbsent(key, mappingFunction);
    if (entries.size() != size) invalidateIndexes();
    return entry;
  }
  
  @Override
  public boolean reload() {
    return manager.load(name(), getClass()) != null;
  }
  
  @Override
  public void onLoad() {
    for (K key : duplicateKeys) {
      manager.platform().warning(l10n.get("repository.duplicate", name(), key));
    }
    duplicateKeys = null;
  }
  
  @JsonGetter("entries")
  private List<E> serialize() {
    return List.copyOf(entries.values());
  }
  
  @JsonSetter("entries")
  private void deserialize(List<E> entries) {
    this.entries.clear();
    
    for (E entry : entries) {
      if (this.entries.put(entry.getKey(), entry) != null) {
        duplicateKeys.add(entry.getKey());
      }
    }
    invalidateIndexes();
  }
}
