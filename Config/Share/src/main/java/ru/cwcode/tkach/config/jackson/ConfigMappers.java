package ru.cwcode.tkach.config.jackson;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.cfg.DefaultCacheProvider;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import ru.cwcode.tkach.config.data.range.DoubleRange;
import ru.cwcode.tkach.config.data.range.IntRange;
import ru.cwcode.tkach.config.data.time.TimeSpan;
import ru.cwcode.tkach.config.jackson.module.*;
import ru.cwcode.tkach.config.jackson.yaml.YmlConfigMapper;
import ru.cwcode.tkach.config.jackson.yaml.comment.DescriptionComments;
import ru.cwcode.tkach.locale.ExtraMessage;
import ru.cwcode.tkach.locale.Message;
import ru.cwcode.tkach.locale.MessageArr;
import ru.cwcode.tkach.locale.data.SoundData;
import ru.cwcode.tkach.locale.translatable.TranslatableMessage;

/**
 * The library's mapper settings without a {@code ConfigManager} or a platform, so tests read
 * fixtures exactly like the production mapper does. Platform modules are separate
 * ({@code PaperConfigMappers} on Paper).
 */
public final class ConfigMappers {
  public static final String LOCALE_MODULE = "cwconfigLocale";

  private ConfigMappers() {
  }

  /** A JSON mapper with the library settings. */
  public static ObjectMapper json() {
    return defaults(new ConfigObjectMapper());
  }

  /** A YAML mapper with the library settings and the production YAML factory. */
  public static ObjectMapper yaml() {
    return defaults(new ConfigObjectMapper(YmlConfigMapper.createYamlFactory())).registerModule(DescriptionComments.module());
  }

  public static ObjectMapper defaults(ObjectMapper mapper) {
    mapper.findAndRegisterModules();
    mapper.setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);
    mapper.setVisibility(PropertyAccessor.GETTER, JsonAutoDetect.Visibility.NONE);
    mapper.setVisibility(PropertyAccessor.SETTER, JsonAutoDetect.Visibility.NONE);
    mapper.setVisibility(PropertyAccessor.IS_GETTER, JsonAutoDetect.Visibility.NONE);
    mapper.configure(MapperFeature.IGNORE_DUPLICATE_MODULE_REGISTRATIONS, true);
    mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    mapper.configure(MapperFeature.ACCEPT_CASE_INSENSITIVE_ENUMS, true);
    mapper.configure(DeserializationFeature.ACCEPT_SINGLE_VALUE_AS_ARRAY, true);

    mapper.registerModule(localeModule());
    mapper.registerModule(new JavaTimeModule());
    return mapper;
  }

  public static SimpleModule localeModule() {
    SimpleModule module = new SimpleModule(LOCALE_MODULE);

    module.addDeserializer(TranslatableMessage.class, new TranslatableMessageDeserializer());
    module.addSerializer(TranslatableMessage.class, new TranslatableMessageSerializer());

    module.addDeserializer(Message.class, new MessageDeserializer());
    module.addDeserializer(ExtraMessage.class, new ExtraMessageDeserializer());
    module.addSerializer(Message.class, new MessageSerializer());

    module.addDeserializer(SoundData.class, new SoundDataDeserializer());
    module.addSerializer(SoundData.class, new SoundDataSerializer());

    module.addDeserializer(MessageArr.class, new MessageArrDeserializer());
    module.addSerializer(MessageArr.class, new MessageArrSerializer());

    module.addDeserializer(Character.class, DigitCharacterDeserializer.WRAPPER);
    module.addDeserializer(Character.TYPE, DigitCharacterDeserializer.PRIMITIVE);

    module.addDeserializer(TimeSpan.class, new TimeSpanDeserializer());
    module.addSerializer(TimeSpan.class, new TimeSpanSerializer());

    module.addKeySerializer(IntRange.class, new IntRangeKeySerializer());
    module.addKeyDeserializer(IntRange.class, new IntRangeKeyDeserializer());

    module.addKeySerializer(DoubleRange.class, new DoubleRangeKeySerializer());
    module.addKeyDeserializer(DoubleRange.class, new DoubleRangeKeyDeserializer());
    return module;
  }

  /**
   * Drops cached (de)serializers so modules and subtypes registered after the first read take
   * effect. A plain {@link ObjectMapper} keeps its root deserializer cache — only a
   * {@link ConfigObjectMapper} is flushed completely.
   */
  public static void flushCaches(ObjectMapper mapper) {
    if (mapper instanceof ConfigObjectMapper configObjectMapper) {
      configObjectMapper.flushCaches();
    } else {
      mapper.setCacheProvider(DefaultCacheProvider.defaultInstance());
    }
  }
}
