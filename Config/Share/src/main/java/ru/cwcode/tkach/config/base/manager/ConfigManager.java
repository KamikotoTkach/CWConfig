package ru.cwcode.tkach.config.base.manager;

import org.jetbrains.annotations.NotNull;
import ru.cwcode.commands.api.Sender;
import ru.cwcode.tkach.config.Utils;
import ru.cwcode.tkach.config.annotation.Reloadable;
import ru.cwcode.tkach.config.base.Config;
import ru.cwcode.tkach.config.base.ConfigPersistOptions;
import ru.cwcode.tkach.config.base.ConfigPlatform;

import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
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
  
  protected HashMap<String, C> configs = new HashMap<>();
  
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
    AtomicBoolean shouldSave = new AtomicBoolean(false);
    
    Optional<V> config;
    Optional<String> data = loader.load(name, options);
    
    if (data.isEmpty()) {
      config = creator.create(name, configClass, options);
    } else {
      ConfigMapper<C>.MappingResult<V> res = data.map(x -> mapper.map(x, configClass, options))
                                                 .orElseThrow();
      
      if (res.getConfig().isEmpty()) {
        shouldSave.set(true);
        
        backupConfigFile(name, options, res.getException().orElse(null));
        
        config = creator.create(name, configClass, options);
      } else {
        config = res.getConfig();
      }
    }
    
    config.ifPresentOrElse(c -> {
      updateConfig(name, c);
      
      if (!options.isSilent() && options.isLogProgress()) {
        platform.info(l10n.get("config.manager.loaded", name));
      }
      
      if (shouldSave.get()) {
        save(c, options);
      }
    }, () -> {
      if (!options.isSilent()) {
        platform.info(l10n.get("config.manager.cantLoad", name));
      }
      platform.disable();
    });
    
    return config.orElse(null);
  }
  
  /**
   * The single path that puts an instance under a name: first load, reload, web editor, fetch.
   * Replacing an existing instance notifies {@link #addReplaceListener replace listeners}.
   */
  public <V extends C> void updateConfig(String name, V instance) {
    C previous = configs.put(name, instance);
    if (previous != null) previous.onUnload();

    instance.setName(name);
    instance.setManager(this);

    instance.onLoad();

    if (previous != null && previous != instance) {
      notifyReplaced(previous, instance);
    }
  }

  public void addReplaceListener(ConfigReplaceListener<? super C> listener) {
    replaceListeners.add(listener);
  }

  private void notifyReplaced(C previous, C current) {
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
  }
  
  public <V extends C> void save(V config) {
    save(config, __ -> {});
  }
  
  public void save(C config, Consumer<ConfigPersistOptions> options) {
    save(config, loadOptions(options));
  }
  
  public void save(C config, ConfigPersistOptions options) {
    if (config == null) return;
    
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
      if (config.saveAllEnabled()) save(config, options);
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
    return Optional.ofNullable(configs.get(name));
  }
}
