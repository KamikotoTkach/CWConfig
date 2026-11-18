package ru.cwcode.tkach.config.jackson;

import com.fasterxml.jackson.databind.Module;
import ru.cwcode.tkach.config.base.Config;
import ru.cwcode.tkach.config.base.ConfigPlatform;
import ru.cwcode.tkach.config.base.manager.*;

public abstract class JacksonConfigManager<C extends Config<C>> extends ConfigManager<C> {
  public JacksonConfigManager(ConfigPlatform configPlatform, ConfigLoader<C> loader, ConfigPersister<C> persister, ConfigMapper<C> mapper, ConfigCreator<C> creator) {
    super(configPlatform, loader, persister, mapper, creator);
  }

  public JacksonConfigManager(ConfigPlatform configPlatform, ConfigPersister<C> persister, ConfigMapper<C> mapper) {
    super(configPlatform, new ConfigLoader<>(), persister, mapper, new ConfigCreator<>());
  }

  /** Sees every module and subtype of {@code parent}, including those registered later. */
  public void inherit(JacksonConfigManager<?> parent) {
    jacksonMapper().inherit(parent.jacksonMapper());
  }

  /** Registers {@code type} under the type id {@code name}; inheriting managers see it too. */
  public void registerSubtype(Class<?> type, String name) {
    jacksonMapper().registerSubtype(type, name);
  }

  public void module(Module module) {
    jacksonMapper().module(module);
  }

  public JacksonConfigMapper<C> jacksonMapper() {
    if (mapper instanceof JacksonConfigMapper<C> jacksonConfigMapper) {
      return jacksonConfigMapper;
    }
    throw new IllegalStateException("Config manager " + platform.name() + " has no Jackson mapper");
  }
}
