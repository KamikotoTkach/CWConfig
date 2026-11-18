package ru.cwcode.tkach.config.jackson;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.cfg.DefaultCacheProvider;

/**
 * An {@link ObjectMapper} whose deserializer caches can be dropped, so a module or subtype
 * registered after the first read is seen by the next one. Settings made on the instance
 * (injectable values, features, modules) are kept.
 */
public class ConfigObjectMapper extends ObjectMapper {
  public ConfigObjectMapper() {
  }

  public ConfigObjectMapper(JsonFactory factory) {
    super(factory);
  }

  protected ConfigObjectMapper(ConfigObjectMapper source) {
    super(source);
  }

  protected ConfigObjectMapper(ConfigObjectMapper source, JsonFactory factory) {
    super(source, factory);
  }

  @Override
  public ObjectMapper copy() {
    _checkInvalidCopy(ConfigObjectMapper.class);
    return new ConfigObjectMapper(this);
  }

  @Override
  public ObjectMapper copyWith(JsonFactory factory) {
    _checkInvalidCopy(ConfigObjectMapper.class);
    return new ConfigObjectMapper(this, factory);
  }

  public void flushCaches() {
    _rootDeserializers.clear();
    setCacheProvider(DefaultCacheProvider.defaultInstance());
  }
}
