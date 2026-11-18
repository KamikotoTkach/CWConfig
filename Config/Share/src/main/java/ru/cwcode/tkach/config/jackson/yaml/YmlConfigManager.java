package ru.cwcode.tkach.config.jackson.yaml;

import ru.cwcode.cwutils.collections.CollectionUtils;
import ru.cwcode.tkach.config.base.ConfigPlatform;
import ru.cwcode.tkach.config.base.manager.ConfigCreator;
import ru.cwcode.tkach.config.base.manager.ConfigLoader;
import ru.cwcode.tkach.config.base.manager.ConfigMapper;
import ru.cwcode.tkach.config.base.manager.ConfigPersister;
import ru.cwcode.tkach.config.jackson.JacksonConfigManager;

public class YmlConfigManager extends JacksonConfigManager<YmlConfig> {
  public YmlConfigManager(ConfigPlatform configPlatform,
                          ConfigLoader<YmlConfig> loader,
                          ConfigPersister<YmlConfig> persister,
                          ConfigMapper<YmlConfig> mapper,
                          ConfigCreator<YmlConfig> creator) {
    super(configPlatform, loader, persister, mapper, creator);
    
    persister.addPreprocessor(getConfigPreprocessor());
  }
  
  public YmlConfigManager(ConfigPlatform configPlatform, ConfigCreator<YmlConfig> creator) {
    this(configPlatform, new ConfigLoader<>(), new ConfigPersister<>(), new YmlConfigMapper(), creator);
  }
  
  public YmlConfigManager(ConfigPlatform configPlatform) {
    super(configPlatform, new ConfigPersister<>(), new YmlConfigMapper());
    
    persister.addPreprocessor(getConfigPreprocessor());
  }
  
  private ConfigPersister.Preprocessor<YmlConfig> getConfigPreprocessor() {
    return (config, data) -> {
      String[] header = config.header();
      if (header != null) {
        data = CollectionUtils.toString(header, "#", "\n", false) + data;
      }
      return data;
    };
  }
  
  @Override
  public YmlConfigMapper mapper() {
    return (YmlConfigMapper) super.mapper();
  }
}
