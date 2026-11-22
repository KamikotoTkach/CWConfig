package ru.cwcode.tkach.config.group;

import ru.cwcode.tkach.config.base.Config;
import ru.cwcode.tkach.config.base.ConfigPersistOptions;
import ru.cwcode.tkach.config.base.manager.ConfigManager;
import ru.cwcode.tkach.config.repository.index.GroupIndex;
import ru.cwcode.tkach.config.repository.index.IndexDuplicate;
import ru.cwcode.tkach.config.repository.index.RepositoryIndex;
import ru.cwcode.tkach.config.repository.index.UniqueIndex;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Every {@code .yml} under one folder of the plugin, read as configs of one class. Members are ordinary
 * configs of the manager — named {@code <directory>/<relative path>} — so web editor, {@code config reload},
 * {@code fetch} and load states work for each file; the group keeps its member map and indexes current
 * after any of them. Create with {@link ConfigManager#group(String, Class)}.
 * <p>
 * The key of a member is its path relative to the folder, without {@code .yml} and the file name prefix.
 */
public class ConfigGroup<V extends Config<?>> {
  private static final Pattern LEGACY_BACKUP_NAME = Pattern.compile(".+ \\d{4}-\\d{2}-\\d{2} \\d{2}-\\d{2}-\\d{2}\\.\\d+\\.yml");

  @SuppressWarnings("rawtypes")
  private final ConfigManager manager;
  private final Class<V> type;
  private final String directory;
  private String prefix = "";

  private final Map<String, V> members = Collections.synchronizedMap(new LinkedHashMap<>());
  private final Collection<V> membersView = Collections.unmodifiableCollection(members.values());
  private final List<RepositoryIndex<?, V, ?>> indexes = new CopyOnWriteArrayList<>();
  private final List<UniqueIndex<?, V>> uniqueIndexes = new CopyOnWriteArrayList<>();
  private final List<Runnable> listeners = new CopyOnWriteArrayList<>();
  private volatile boolean reloadingGroup;

  @SuppressWarnings("rawtypes")
  public ConfigGroup(ConfigManager manager, String directory, Class<V> type) {
    this.manager = manager;
    this.directory = directory;
    this.type = type;
  }

  /** Only files whose name starts with {@code prefix} belong to the group; the prefix is not part of the key. */
  public ConfigGroup<V> prefix(String prefix) {
    this.prefix = prefix;
    return this;
  }

  public <I> UniqueIndex<I, V> uniqueIndex(Function<? super V, ? extends I> keyOf) {
    UniqueIndex<I, V> index = new UniqueIndex<>(this::all, keyOf, Config::name, this::reportDuplicateIndexKeys);
    indexes.add(index);
    uniqueIndexes.add(index);
    return index;
  }

  public <I> GroupIndex<I, V> groupIndex(Function<? super V, ? extends I> keyOf) {
    GroupIndex<I, V> index = new GroupIndex<>(this::all, keyOf);
    indexes.add(index);
    return index;
  }

  /** Runs after the group changed: a whole-group reload (once) or a reload of one member. */
  public void onReload(Runnable listener) {
    listeners.add(listener);
  }

  public String directory() {
    return directory;
  }

  public Class<V> type() {
    return type;
  }

  public Optional<V> get(String key) {
    return Optional.ofNullable(members.get(key));
  }

  /** Loads the member, writing a file with defaults when there is none. */
  public V getOrCreate(String key) {
    V existing = members.get(key);
    if (existing != null) return existing;

    V loaded = load(nameOf(key));
    members.put(key, loaded);
    changed();
    return loaded;
  }

  /** A live read-only view in file order. */
  public Collection<V> all() {
    return membersView;
  }

  public Set<String> keys() {
    synchronized (members) {
      return Set.copyOf(members.keySet());
    }
  }

  /**
   * Reads the folder again: existing members are reloaded in place, new files join, members whose
   * file is gone are unloaded. Listeners run once. Returns the number of members.
   */
  public int reload() {
    Path folder = folder();
    List<String> names = scan(folder);

    Map<String, V> loaded = new LinkedHashMap<>();
    int failed = 0;
    reloadingGroup = true;
    try {
      for (String name : names) {
        try {
          loaded.put(keyOf(name), load(name));
        } catch (RuntimeException e) {
          failed++;
          manager.platform().warning("Cannot load config " + name + " of group " + directory, e);
        }
      }

      synchronized (members) {
        for (String key : members.keySet()) {
          if (!loaded.containsKey(key)) manager.unload(nameOf(key));
        }
        members.clear();
        members.putAll(loaded);
      }
    } finally {
      reloadingGroup = false;
    }

    manager.platform().info("Loaded config group '" + directory + "': " + loaded.size()
                            + (failed == 0 ? "" : "/" + names.size() + ", " + failed + " failed"));
    changed();
    return loaded.size();
  }

  /** Whether {@code name} is a config name this group owns (whether loaded or not). */
  public boolean owns(String name) {
    if (name == null || !name.startsWith(directory + File.separator)) return false;
    String fileName = name.substring(name.lastIndexOf(File.separatorChar) + 1);
    return fileName.startsWith(prefix);
  }

  /** Called by the manager after a member was reloaded or replaced on its own. */
  public void memberReplaced(Config<?> config) {
    if (reloadingGroup || !type.isInstance(config) || !owns(config.name())) return;

    members.put(keyOf(config.name()), type.cast(config));
    changed();
  }

  @SuppressWarnings("unchecked")
  private V load(String name) {
    Consumer<ConfigPersistOptions> options = persistOptions -> persistOptions.logProgress(false);
    V config = (V) manager.load(name, type, options);
    if (config == null) throw new IllegalStateException("Config " + name + " was not loaded");
    return config;
  }

  private void reportDuplicateIndexKeys(List<? extends IndexDuplicate<?>> duplicates) {
    manager.platform().warning(IndexDuplicate.warning("config.group.index.duplicate", directory, duplicates));
    for (IndexDuplicate<?> duplicate : duplicates) {
      manager.addLoadProblem(duplicate.ignored(), "Index key '" + duplicate.key() + "' is already taken by " + duplicate.kept()
                                                  + ", this file is ignored by the index");
    }
  }

  private void changed() {
    indexes.forEach(RepositoryIndex::invalidate);
    // build unique indexes now, so a duplicate key is reported on every reload and not on a later lookup
    uniqueIndexes.forEach(UniqueIndex::duplicates);
    for (Runnable listener : listeners) {
      try {
        listener.run();
      } catch (RuntimeException e) {
        manager.platform().warning("Reload listener of config group " + directory + " failed", e);
      }
    }
  }

  private List<String> scan(Path folder) {
    try {
      Files.createDirectories(folder);
    } catch (IOException e) {
      manager.platform().warning("Cannot create folder of config group " + directory, e);
      return List.of();
    }

    Path backups = manager.getBackupFolder();
    try (Stream<Path> paths = Files.walk(folder)) {
      return paths.filter(Files::isRegularFile)
                  .filter(path -> path.getFileName().toString().endsWith(".yml"))
                  .filter(path -> !path.startsWith(backups))
                  .filter(path -> !LEGACY_BACKUP_NAME.matcher(path.getFileName().toString()).matches())
                  .filter(path -> path.getFileName().toString().startsWith(prefix))
                  .map(path -> nameOf(folder, path))
                  .sorted()
                  .toList();
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot read folder of config group " + directory, e);
    }
  }

  private Path folder() {
    return manager.platform().dataFolder().resolve(directory);
  }

  private String nameOf(Path folder, Path file) {
    String relative = folder.relativize(file).toString()
                            .replace('\\', File.separatorChar)
                            .replace('/', File.separatorChar);
    return directory + File.separator + relative.substring(0, relative.length() - ".yml".length());
  }

  String keyOf(String name) {
    String relative = name.substring(directory.length() + 1);
    int separator = relative.lastIndexOf(File.separatorChar);
    String folder = separator == -1 ? "" : relative.substring(0, separator + 1);
    String fileName = relative.substring(separator + 1);
    return folder + (fileName.startsWith(prefix) ? fileName.substring(prefix.length()) : fileName);
  }

  String nameOf(String key) {
    int separator = key.lastIndexOf(File.separatorChar);
    String folder = separator == -1 ? "" : key.substring(0, separator + 1);
    return directory + File.separator + folder + prefix + key.substring(separator + 1);
  }
}
