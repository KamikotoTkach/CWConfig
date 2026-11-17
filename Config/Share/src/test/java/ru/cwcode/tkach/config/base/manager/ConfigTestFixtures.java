package ru.cwcode.tkach.config.base.manager;

import com.fasterxml.jackson.databind.Module;
import ru.cwcode.tkach.config.annotation.ReadOnly;
import ru.cwcode.tkach.config.base.Config;
import ru.cwcode.tkach.config.base.ConfigPersistOptions;
import ru.cwcode.tkach.config.base.ConfigPlatform;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** A manager over a temp folder whose mapper understands one word: files starting with {@link #BROKEN} fail. */
final class ConfigTestFixtures {
  static final String BROKEN = "broken";
  static final String SAVED = "saved: true\n";

  private ConfigTestFixtures() {
  }

  static ConfigManager<TestConfig> manager(Path dataFolder) {
    return new ConfigManager<>(new TestPlatform(dataFolder), new ConfigLoader<>(), new ConfigPersister<>(), new StubMapper(), new ConfigCreator<>()) {};
  }

  public static class TestConfig extends Config<TestConfig> {
    transient boolean loaded;
    transient boolean unloaded;
    transient List<String> problemsToReport = List.of();

    @Override
    public void onLoad() {
      loaded = true;
    }

    @Override
    public void onUnload() {
      unloaded = true;
    }

    @Override
    public void validate(List<String> problems) {
      problems.addAll(problemsToReport);
    }
  }

  @ReadOnly
  public static class ReadOnlyConfig extends TestConfig {
  }

  public static class ThrowingValidationConfig extends TestConfig {
    @Override
    public void validate(List<String> problems) {
      throw new IllegalStateException("no data");
    }
  }

  static class StubMapper extends ConfigMapper<TestConfig> {
    @Override
    public <V extends TestConfig> MappingResult<V> map(String string, Class<V> configClass, ConfigPersistOptions persistOptions) {
      if (string.startsWith(BROKEN)) {
        return new MappingResult<>(null, new MappingException(1, 3, "unexpected"));
      }

      try {
        return new MappingResult<>(configClass.getDeclaredConstructor().newInstance(), null);
      } catch (ReflectiveOperationException e) {
        throw new IllegalStateException(e);
      }
    }

    @Override
    public Optional<String> map(TestConfig config, ConfigPersistOptions persistOptions) {
      return Optional.of(SAVED);
    }
  }

  record TestPlatform(Path dataFolder, String name, List<String> warnings) implements ConfigPlatform {
    TestPlatform(Path dataFolder) {
      this(dataFolder, "test-" + UUID.randomUUID(), new ArrayList<>());
    }

    @Override
    public List<Module> additionalJacksonModules() {
      return List.of();
    }

    @Override
    public void info(String message) {
    }

    @Override
    public void warning(String message) {
      warnings.add(message);
    }

    @Override
    public void runAsync(Runnable runnable) {
      runnable.run();
    }

    @Override
    public void schedule(Runnable runnable, Duration frequency, boolean async) {
    }

    @Override
    public void disable() {
    }
  }
}
