package ru.cwcode.tkach.config.jackson.yaml;

import com.fasterxml.jackson.core.JsonLocation;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.fasterxml.jackson.dataformat.yaml.YAMLGenerator;
import org.yaml.snakeyaml.LoaderOptions;
import ru.cwcode.tkach.config.base.ConfigPersistOptions;
import ru.cwcode.tkach.config.jackson.ConfigObjectMapper;
import ru.cwcode.tkach.config.jackson.JacksonConfigMapper;
import ru.cwcode.tkach.config.jackson.yaml.comment.CommentingYamlFactory;
import ru.cwcode.tkach.config.jackson.yaml.comment.DescriptionComments;

import java.util.Optional;

public class YmlConfigMapper extends JacksonConfigMapper<YmlConfig> {
  public YmlConfigMapper() {
    super();
  }

  @Override
  public <V extends YmlConfig> MappingResult<V> map(String string, Class<V> configClass, ConfigPersistOptions persistOptions) {
    try {
      return new MappingResult<V>(mapper.readValue(string, configClass), null);
    } catch (JsonProcessingException e) {
      JsonLocation location = e.getLocation();
      int line = location == null ? 0 : location.getLineNr();
      int column = location == null ? 0 : location.getColumnNr();
      warning("Cannot read %s at line %s, column %s: %s".formatted(configClass.getSimpleName(), line, column, e.getOriginalMessage()), null);
      return new MappingResult<V>(null, new MappingException(line, column, e.getMessage()));
    }
  }

  @Override
  public Optional<String> map(YmlConfig config, ConfigPersistOptions persistOptions) {
    try {
      return Optional.ofNullable(mapper.writeValueAsString(config));
    } catch (JsonProcessingException e) {
      warning("Cannot serialize config " + config.name(), e);
      return Optional.empty();
    }
  }

  @Override
  protected ObjectMapper createObjectMapper() {
    ObjectMapper mapper = new ConfigObjectMapper(createYamlFactory());
    mapper.registerModule(DescriptionComments.module());
    return mapper;
  }

  public static YAMLFactory createYamlFactory() {
    LoaderOptions loaderOptions = new LoaderOptions();
    loaderOptions.setCodePointLimit(100 * 1024 * 1024);

    return new CommentingYamlFactory(YAMLFactory.builder()
                                                .disable(YAMLGenerator.Feature.SPLIT_LINES)
                                                .enable(YAMLGenerator.Feature.MINIMIZE_QUOTES)
                                                .enable(YAMLGenerator.Feature.ALWAYS_QUOTE_NUMBERS_AS_STRINGS)
                                                .loaderOptions(loaderOptions));
  }
}
