package ru.cwcode.tkach.config.jackson;

import com.fasterxml.jackson.databind.Module;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.NamedType;
import com.fasterxml.jackson.databind.module.SimpleModule;
import ru.cwcode.tkach.config.base.Config;
import ru.cwcode.tkach.config.base.ConfigPersistOptions;
import ru.cwcode.tkach.config.base.manager.ConfigManager;
import ru.cwcode.tkach.config.base.manager.ConfigMapper;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Modules registered here, and those of {@link #inherit inherited} mappers, reach the live mapper
 * at any time: registering one drops the deserializer caches of this mapper and of every
 * descendant. A config read before the registration sees it only after its next reload.
 */
public abstract class JacksonConfigMapper<C extends Config<C>> extends ConfigMapper<C> {
  private static final String SUBTYPE_MODULE_PREFIX = "cwconfig-subtype:";

  protected ObjectMapper mapper;
  final Map<Object, Module> registeredModules = Collections.synchronizedMap(new LinkedHashMap<>());
  private final List<JacksonConfigMapper<?>> parents = new CopyOnWriteArrayList<>();
  private final List<JacksonConfigMapper<?>> children = new CopyOnWriteArrayList<>();

  public JacksonConfigMapper() {
  }

  protected abstract ObjectMapper createObjectMapper();

  public ObjectMapper getMapper() {
    return mapper;
  }

  @Override
  public void setConfigManager(ConfigManager<C> configManager) {
    super.setConfigManager(configManager);

    configureObjectMapper(mapper = createObjectMapper());
  }

  @Override
  public <V extends C> MappingResult<V> map(String string, Class<V> configClass, ConfigPersistOptions persistOptions) {
    return new MappingResult<V>(null, null);
  }

  @Override
  public Optional<String> map(C config, ConfigPersistOptions persistOptions) {
    return Optional.empty();
  }

  public void module(Module module) {
    registeredModules.put(module.getModuleName(), module);
    apply(module);
  }

  /** Registers {@code type} under the type id {@code name} for polymorphic fields. */
  public void registerSubtype(Class<?> type, String name) {
    SimpleModule module = new SimpleModule(SUBTYPE_MODULE_PREFIX + type.getName() + "#" + name);
    module.registerSubtypes(new NamedType(type, name));
    module(module);
  }

  /**
   * Makes every module of {@code parent} — including those registered later — part of this mapper.
   * Replaces copying settings with {@code parent.configureObjectMapper(thisMapper)}.
   */
  public void inherit(JacksonConfigMapper<?> parent) {
    if (parent == this || parent.inheritsFrom(this)) {
      throw new IllegalArgumentException("Config mapper cannot inherit itself or its descendant");
    }
    if (parents.contains(parent)) return;

    parents.add(parent);
    parent.children.add(this);

    parent.effectiveModules().values().forEach(this::apply);
  }

  /** Own modules and those of inherited mappers, parents first. */
  public Map<Object, Module> effectiveModules() {
    Map<Object, Module> modules = new LinkedHashMap<>();
    for (JacksonConfigMapper<?> parent : parents) {
      modules.putAll(parent.effectiveModules());
    }
    synchronized (registeredModules) {
      modules.putAll(registeredModules);
    }
    return modules;
  }

  private boolean inheritsFrom(JacksonConfigMapper<?> ancestor) {
    for (JacksonConfigMapper<?> parent : parents) {
      if (parent == ancestor || parent.inheritsFrom(ancestor)) return true;
    }
    return false;
  }

  private void apply(Module module) {
    if (mapper != null) {
      mapper.registerModule(module);
      ConfigMappers.flushCaches(mapper);
    }
    children.forEach(child -> child.apply(module));
  }

  public void configureObjectMapper(ObjectMapper mapper) {
    ConfigMappers.defaults(mapper);

    for (Module additionalJacksonModule : configManager.platform().additionalJacksonModules()) {
      mapper.registerModule(additionalJacksonModule);
    }

    for (Module module : effectiveModules().values()) {
      mapper.registerModule(module);
    }
  }

  /** Logs through the platform; a {@code null} throwable logs the message alone. */
  protected void warning(String message, Throwable throwable) {
    if (configManager != null && throwable == null) {
      configManager.platform().warning(message);
    } else if (configManager != null) {
      configManager.platform().warning(message, throwable);
    } else {
      Logger.getAnonymousLogger().log(Level.WARNING, message, throwable);
    }
  }
}
