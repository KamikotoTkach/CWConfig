package ru.cwcode.tkach.config.base.manager;

import org.jetbrains.annotations.NotNull;
import ru.cwcode.commands.api.Sender;
import ru.cwcode.tkach.config.Utils;
import ru.cwcode.tkach.config.annotation.ReadOnly;
import ru.cwcode.tkach.config.annotation.Reloadable;
import ru.cwcode.tkach.config.base.Config;
import ru.cwcode.tkach.config.base.ConfigInstances;
import ru.cwcode.tkach.config.base.ConfigPersistOptions;
import ru.cwcode.tkach.config.base.ConfigPlatform;
import ru.cwcode.tkach.config.base.data.ConfigLoadState;
import ru.cwcode.tkach.config.base.data.ConfigLoadStatus;
import ru.cwcode.tkach.config.base.data.LoadedText;
import ru.cwcode.tkach.config.group.ConfigGroup;

import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static ru.cwcode.tkach.config.server.ServerPlatform.l10n;

public abstract class ConfigManager<C extends Config<C>> {
  public final static Map<String, ConfigManager<? extends Config<?>>> managers = new ConcurrentHashMap<>();
  public static final String BACKUP_FOLDER = "backups";

  private final List<ConfigReplaceListener<? super C>> replaceListeners = new CopyOnWriteArrayList<>();

  protected final ConfigPlatform platform;
  
  protected final ConfigLoader<C> loader; //file->str
  protected final ConfigPersister<C> persister; //str->file
  protected final ConfigMapper<C> mapper; //str > obj, obj>str
  protected final ConfigCreator<C> creator; //null -> init
  
  protected final Map<String, C> configs = new ConcurrentHashMap<>();
  private final Map<String, ConfigLoadState> loadStates = new ConcurrentHashMap<>();
  private final Map<String, ConfigGroup<?>> groups = new ConcurrentHashMap<>();
  
  public ConfigManager(ConfigPlatform configPlatform,
                       ConfigLoader<C> loader,
                       ConfigPersister<C> persister,
                       ConfigMapper<C> mapper,
                       ConfigCreator<C> creator) {
    //
    this.platform = configPlatform;
    this.loader = loader;
    this.persister = persister;
    this.mapper = mapper;
    this.creator = creator;
    
    loader.setConfigManager(this);
    persister.setConfigManager(this);
    mapper.setConfigManager(this);
    creator.setConfigManager(this);
    
    managers.put(configPlatform.name(), this);
  }
  
  @NotNull
  private static ConfigPersistOptions loadOptions(Consumer<ConfigPersistOptions> options) {
    ConfigPersistOptions persistOptions = new ConfigPersistOptions();
    options.accept(persistOptions);
    return persistOptions;
  }
  
  public ConfigLoader<C> loader() {
    return loader;
  }
  
  public ConfigPersister<C> persister() {
    return persister;
  }
  
  public ConfigMapper<C> mapper() {
    return mapper;
  }
  
  public ConfigPlatform platform() {
    return platform;
  }
  
  public <V extends C> V load(String name, Class<V> configClass) {
    return load(name, configClass, ConfigPersistOptions.DEFAULT);
  }
  
  public <V extends C> V load(String name, Class<V> configClass, Consumer<ConfigPersistOptions> options) {
    return load(name, configClass, loadOptions(options));
  }
  
  public <V extends C> V load(String name, Class<V> configClass, ConfigPersistOptions options) {
    Optional<V> config;
    Optional<LoadedText> data;
    ConfigLoadStatus status;
    ConfigMapper.MappingException error = null;
    Path backup = null;

    try {
      data = loader.loadText(name, options);
    } catch (UncheckedIOException e) {
      platform.warning("Cannot read config " + name, e.getCause());
      data = Optional.empty();
      error = new ConfigMapper.MappingException(0, 0, "Cannot read file: " + e.getCause());
    }
    boolean environmentSubstituted = data.map(text -> Utils.containsResolvedEnvironmentPlaceholder(text.raw())).orElse(false);

    if (error != null) {
      status = ConfigLoadStatus.FALLBACK;
      backup = backup(name, options, error);
      config = creator.create(name, configClass, options);
    } else if (data.isEmpty()) {
      status = ConfigLoadStatus.CREATED;
      config = creator.create(name, configClass, options);
    } else {
      ConfigMapper<C>.MappingResult<V> res = mapper.map(data.get().processed(), configClass, options);

      if (res.getConfig().isEmpty()) {
        status = ConfigLoadStatus.FALLBACK;
        error = res.getException().orElse(null);
        backup = backup(name, options, error);

        config = creator.create(name, configClass, options);
      } else {
        status = ConfigLoadStatus.READ;
        config = res.getConfig();
      }
    }

    if (config.isEmpty()) {
      if (!options.isSilent()) {
        platform.info(l10n.get("config.manager.cantLoad", name));
      }
      platform.disable();
      return null;
    }

    V installed = install(name, config.get(), status, error, backup, environmentSubstituted);

    if (!options.isSilent() && options.isLogProgress()) {
      platform.info(l10n.get("config.manager.loaded", name));
    }

    if (status == ConfigLoadStatus.FALLBACK && canSave(installed)) {
      save(installed, options);
    }

    return installed;
  }

  /**
   * The single path that puts an instance under a name: first load, reload, web editor, fetch.
   * Reloading an instance already installed under the name copies the new state into it (see
   * {@link #install}); {@link #findConfig} then still returns the old object.
   */
  public <V extends C> void updateConfig(String name, V instance) {
    boolean environmentSubstituted = findLoadState(name).map(ConfigLoadState::environmentSubstituted).orElse(false);
    install(name, instance, ConfigLoadStatus.READ, null, null, environmentSubstituted);
  }

  /**
   * A reload keeps the installed object: the fresh instance's fields are copied into it, so a config
   * held by another plugin or captured anywhere stays current. A different class under the same name,
   * or a class whose fields cannot be copied, is replaced as a new object instead. Either way
   * {@link #addReplaceListener replace listeners} are notified — with the same object twice for an
   * in-place reload.
   */
  @SuppressWarnings("unchecked")
  private <V extends C> V install(String name,
                                  V instance,
                                  ConfigLoadStatus status,
                                  ConfigMapper.MappingException error,
                                  Path backup,
                                  boolean environmentSubstituted) {
    C previous = configs.get(name);
    if (previous != null) previous.onUnload();

    V installed = previous != null && previous != instance && reloadInPlace(instance, previous) ? (V) previous : instance;
    configs.put(name, installed);

    installed.setName(name);
    installed.setManager(this);

    ConfigInstances.resetDerived(installed);
    installed.onLoad();

    List<String> problems = validate(installed);
    loadStates.put(name, new ConfigLoadState(name, status, error, backup, problems, environmentSubstituted, Instant.now()));

    if (previous != null && previous != instance) {
      notifyReplaced(previous, installed);
    }
    return installed;
  }

  private boolean reloadInPlace(C fresh, C previous) {
    if (fresh.getClass() != previous.getClass()) return false;

    try {
      ConfigInstances.copyState(fresh, previous);
      return true;
    } catch (ReflectiveOperationException | RuntimeException e) {
      platform.warning("Cannot reload config " + previous.name() + " in place, replacing the object", e);
      return false;
    }
  }

  private List<String> validate(C instance) {
    List<String> problems = new ArrayList<>();
    ConfigInstances.computeEager(instance, problems);
    try {
      instance.validate(problems);
    } catch (Exception e) {
      problems.add("validate() failed: " + e);
      platform.warning("Validation of config " + instance.name() + " failed", e);
    }

    if (!problems.isEmpty()) {
      StringBuilder block = new StringBuilder("Config ").append(instance.name())
                                                        .append(" loaded with ")
                                                        .append(problems.size())
                                                        .append(" problem(s):");
      problems.forEach(problem -> block.append("\n - ").append(problem));
      platform.warning(block.toString());
    }

    return problems;
  }

  public Optional<ConfigLoadState> findLoadState(String name) {
    return Optional.ofNullable(loadStates.get(name));
  }

  /** Adds a remark to the current load state of {@code name}; it lasts until the config is loaded again. */
  public void addLoadProblem(String name, String problem) {
    loadStates.computeIfPresent(name, (key, state) -> {
      if (state.problems().contains(problem)) return state;
      List<String> problems = new ArrayList<>(state.problems());
      problems.add(problem);
      return new ConfigLoadState(state.name(), state.status(), state.error(), state.backup(), problems,
                                 state.environmentSubstituted(), state.loadedAt());
    });
  }

  /** Load states of every config of this manager, for health checks. */
  public Collection<ConfigLoadState> getLoadStates() {
    return Collections.unmodifiableCollection(loadStates.values());
  }

  /**
   * {@link ReadOnly} classes and configs whose file had resolved {@code ${ENV}} placeholders are
   * never written over an existing file; writing the defaults of a missing file is allowed.
   */
  public boolean isReadOnly(C config) {
    return config.getClass().isAnnotationPresent(ReadOnly.class)
           || findLoadState(config.name()).map(ConfigLoadState::environmentSubstituted).orElse(false);
  }

  public boolean canSave(C config) {
    return !isReadOnly(config) || !Files.exists(getPath(config.name()));
  }

  public void addReplaceListener(ConfigReplaceListener<? super C> listener) {
    replaceListeners.add(listener);
  }

  /**
   * A group of configs of {@code type} — every {@code .yml} under {@code directory} — read now. A second
   * call with the same directory returns the existing group.
   */
  @SuppressWarnings("unchecked")
  public <V extends C> ConfigGroup<V> group(String directory, Class<V> type) {
    return group(directory, type, group -> {});
  }

  /** As {@link #group(String, Class)}, with {@code setup} (prefix, indexes, listeners) applied before the first read. */
  @SuppressWarnings("unchecked")
  public <V extends C> ConfigGroup<V> group(String directory, Class<V> type, Consumer<ConfigGroup<V>> setup) {
    ConfigGroup<?> existing = groups.get(directory);
    if (existing != null) {
      if (existing.type() != type) {
        throw new IllegalArgumentException("Config group " + directory + " already holds " + existing.type().getName());
      }
      return (ConfigGroup<V>) existing;
    }

    ConfigGroup<V> group = new ConfigGroup<>(this, directory, type);
    setup.accept(group);
    groups.put(directory, group);
    group.reload();
    return group;
  }

  public Collection<ConfigGroup<?>> getGroups() {
    return Collections.unmodifiableCollection(groups.values());
  }

  public Optional<ConfigGroup<?>> findGroup(String directory) {
    return Optional.ofNullable(groups.get(directory));
  }

  /** Forgets a config without saving it: {@code onUnload}, then it is gone from lookups and load states. */
  public void unload(String name) {
    C config = configs.remove(name);
    loadStates.remove(name);
    if (config != null) config.onUnload();
  }

  /** {@link Reloadable} configs and members of a group can be reloaded by name. */
  public boolean isReloadable(C config) {
    return config instanceof Reloadable || ownerGroup(config.name()).isPresent();
  }

  private Optional<ConfigGroup<?>> ownerGroup(String name) {
    return groups.values().stream().filter(group -> group.owns(name)).findFirst();
  }

  private void notifyReplaced(C previous, C current) {
    ownerGroup(current.name()).ifPresent(group -> group.memberReplaced(current));
    for (ConfigReplaceListener<? super C> listener : replaceListeners) {
      try {
        listener.onReplace(previous, current);
      } catch (Exception e) {
        platform.warning("Config replace listener failed for " + current.name(), e);
      }
    }
  }

  public void backupConfigFile(String name, Consumer<ConfigPersistOptions> options) {
    backupConfigFile(name, loadOptions(options), null);
  }

  /**
   * Backups live in {@value #BACKUP_FOLDER}/ so folder scanners (config groups) never load a copy
   * of a broken file as one more config.
   */
  public void backupConfigFile(String name, ConfigPersistOptions options, ConfigMapper.MappingException mappingException) {
    backup(name, options, mappingException);
  }

  private Path backup(String name, ConfigPersistOptions options, ConfigMapper.MappingException mappingException) {
    Path original = getPath(name);
    String timestamp = new Timestamp(System.currentTimeMillis()).toString().replace(":", "-");
    Path backup = getBackupFolder().resolve(name + " " + timestamp + ".yml");
    
    if (!options.isSilent()) {
      platform.warning(l10n.get("config.manager.backup", name, backup));
    }
    
    Utils.copy(original, backup);
    
    if (mappingException != null && mappingException.line() > 0) {
      Utils.appendTextToLine(backup, mappingException.line(), " # !!!WRONG!!! Column %s: %s".formatted(mappingException.column(), mappingException.message()).replace('\n',' '));
    }
    return backup;
  }
  
  public <V extends C> void save(V config) {
    save(config, __ -> {});
  }
  
  public void save(C config, Consumer<ConfigPersistOptions> options) {
    save(config, loadOptions(options));
  }
  
  public void save(C config, ConfigPersistOptions options) {
    if (config == null) return;

    if (!canSave(config)) {
      if (!options.isSilent()) {
        platform.warning(l10n.get("config.manager.readOnly", config.name()));
      }
      return;
    }

    mapper.map(config, options)
          .ifPresentOrElse(data -> {
            persister.persist(config, data, getPath(config.name()), options);
          }, () -> {
            if (!options.isSilent()) {
              platform.info(l10n.get("config.manager.cantMap", config.name()));
            }
          });
  }
  
  public void saveAll() {
    saveAll(__ -> {});
  }
  
  public void saveAll(Consumer<ConfigPersistOptions> options) {
    saveAll(loadOptions(options));
  }
  
  public void saveAll(ConfigPersistOptions options) {
    if (options.isAsync()) {
      options.async(false); //не лучшая идея, но проблем пока что быть не должно
      
      platform.runAsync(() -> {
        saveAll0(options);
      });
    } else {
      saveAll0(options);
    }
  }
  
  public boolean reload(Sender sender, C config) {
    if (!(config instanceof Reloadable) && ownerGroup(config.name()).isPresent()) {
      @SuppressWarnings("unchecked")
      Class<? extends C> type = (Class<? extends C>) config.getClass();
      boolean reloaded = load(config.name(), type) != null;
      sender.sendMessage(l10n.get(reloaded ? "config.manager.reloaded" : "config.manager.cantReload", config.name()));
      return reloaded;
    }

    if (config instanceof Reloadable reloadable) {
      if (reloadable.reload()) {
        sender.sendMessage(l10n.get("config.manager.reloaded", config.name()));
        return true;
      } else {
        sender.sendMessage(l10n.get("config.manager.cantReload", config.name()));
        return false;
      }
    }
    
    return false;
  }
  
  public List<C> reloadAll(Sender sender) {
    List<C> reloaded = new ArrayList<>();
    
    configs.forEach((name, config) -> {
      if (reload(sender, config)) {
        findConfig(config.name()).ifPresent(reloaded::add);
      }
    });
    
    return reloaded;
  }
  
  protected void saveAll0(ConfigPersistOptions options) {
    if (!options.isSilent()) {
      platform.info(l10n.get("config.manager.saveAll"));
    }
    
    configs.values().forEach(config -> {
      if (config.saveAllEnabled() && canSave(config)) save(config, options);
    });
  }
  
  public Path getPath(String name) {
    return platform.dataFolder().resolve(name + ".yml");
  }

  public Path getBackupFolder() {
    return platform.dataFolder().resolve(BACKUP_FOLDER);
  }
  
  public <V extends C> String toString(V config) {
    String data = mapper.map(config, ConfigPersistOptions.DEFAULT).orElse(null);
    return persister.preprocessor.preprocess(config, data);
  }
  
  public Set<String> getConfigNames(Predicate<C> predicate) {
    return configs.values().stream()
                  .filter(predicate)
                  .map(Config::name)
                  .collect(Collectors.toSet());
  }
  
  public void scheduleAutosave(Duration frequency, Consumer<ConfigPersistOptions> options) {
    platform.schedule(() -> saveAll(loadOptions(options)), frequency, loadOptions(options).isAsync());
  }
  
  public Optional<C> findConfig(String name) {
    return name == null ? Optional.empty() : Optional.ofNullable(configs.get(name));
  }
}
