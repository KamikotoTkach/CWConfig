package ru.cwcode.tkach.config.base.manager;

import ru.cwcode.tkach.config.Utils;
import ru.cwcode.tkach.config.base.Config;
import ru.cwcode.tkach.config.base.ConfigPersistOptions;
import ru.cwcode.tkach.config.base.data.LoadedText;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Optional;

import static ru.cwcode.tkach.config.server.ServerPlatform.l10n;

public class ConfigLoader<C extends Config<C>> {
  ConfigManager<? extends C> configManager;
  Preprocessor preprocessor = Utils.getEnvironmentReplacerPreprocessor();
  
  public void setConfigManager(ConfigManager<? extends C> configManager) {
    this.configManager = configManager;
  }
  
  public Optional<String> load(String name, ConfigPersistOptions options) {
    return loadText(name, options).map(LoadedText::processed);
  }

  /**
   * Empty when the file is missing or blank.
   *
   * @throws UncheckedIOException when the file exists but cannot be read
   */
  public Optional<LoadedText> loadText(String name, ConfigPersistOptions options) {
    if (!options.isSilent() && options.isLogProgress()) {
      configManager.platform.info(l10n.get("config.loader.loading", name));
    }
    
    Path path = configManager.getPath(name);
    
    String str;
    try {
      str = Utils.readFile(path).orElse("");
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot read " + path, e);
    }
    
    if (str.isEmpty()) {
      if (!options.isSilent()) {
        configManager.platform.info(l10n.get("config.loader.cantLoad", name));
      }
      
      return Optional.empty();
    }
    
    if (!options.isSilent() && options.isLogProgress()) {
      configManager.platform.info(l10n.get("config.loader.loaded", name));
    }
    
    return Optional.of(new LoadedText(str, preprocessor.preprocess(str)));
  }
  
  public void addPreprocessor(ConfigLoader.Preprocessor preprocessor) {
    Preprocessor previous = this.preprocessor;
    
    this.preprocessor = (data) -> preprocessor.preprocess(previous.preprocess(data));
  }
  
  public interface Preprocessor {
    String preprocess(String data);
  }
}
