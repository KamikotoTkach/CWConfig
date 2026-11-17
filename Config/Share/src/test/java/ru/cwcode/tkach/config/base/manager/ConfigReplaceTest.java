package ru.cwcode.tkach.config.base.manager;

import com.fasterxml.jackson.databind.Module;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.cwcode.tkach.config.base.Config;
import ru.cwcode.tkach.config.base.ConfigPersistOptions;
import ru.cwcode.tkach.config.base.ConfigPlatform;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class ConfigReplaceTest {
  private static final String BROKEN = "broken";

  @Rule
  public TemporaryFolder folder = new TemporaryFolder();

  @Test
  public void firstLoadIsNotAReplacement() throws IOException {
    ConfigManager<TestConfig> manager = manager();
    List<TestConfig[]> replaced = new ArrayList<>();
    manager.addReplaceListener((previous, current) -> replaced.add(new TestConfig[]{previous, current}));

    manager.updateConfig("Main", new TestConfig());

    assertTrue(replaced.isEmpty());
  }

  @Test
  public void replacementReportsBothInstancesAfterOnLoad() throws IOException {
    ConfigManager<TestConfig> manager = manager();
    TestConfig first = new TestConfig();
    TestConfig second = new TestConfig();
    List<TestConfig[]> replaced = new ArrayList<>();
    manager.addReplaceListener((previous, current) -> {
      assertTrue("onLoad must run before listeners", current.loaded);
      replaced.add(new TestConfig[]{previous, current});
    });

    manager.updateConfig("Main", first);
    manager.updateConfig("Main", second);
    manager.updateConfig("Main", second);

    assertEquals(1, replaced.size());
    assertSame(first, replaced.get(0)[0]);
    assertSame(second, replaced.get(0)[1]);
    assertTrue(first.unloaded);
  }

  @Test
  public void failingListenerDoesNotStopOthers() throws IOException {
    ConfigManager<TestConfig> manager = manager();
    List<TestConfig> reached = new ArrayList<>();
    manager.addReplaceListener((previous, current) -> {
      throw new IllegalStateException("boom");
    });
    manager.addReplaceListener((previous, current) -> reached.add(current));

    manager.updateConfig("Main", new TestConfig());
    manager.updateConfig("Main", new TestConfig());

    assertEquals(1, reached.size());
  }

  @Test
  public void reloadOfBrokenFileKeepsBackupOutOfTheConfigFolder() throws IOException {
    ConfigManager<TestConfig> manager = manager();
    Path original = manager.getPath("group/Quest");
    Files.createDirectories(original.getParent());
    Files.writeString(original, BROKEN);

    TestConfig config = manager.load("group/Quest", TestConfig.class, options -> options.silent(true));

    assertTrue(config != null);
    try (Stream<Path> groupFiles = Files.list(original.getParent())) {
      assertEquals(List.of(original), groupFiles.toList());
    }
    try (Stream<Path> backups = Files.list(manager.getBackupFolder().resolve("group"))) {
      List<Path> copies = backups.toList();
      assertEquals(1, copies.size());
      String name = copies.get(0).getFileName().toString();
      assertTrue(name, name.startsWith("Quest ") && name.endsWith(".yml"));
      assertTrue(Files.readString(copies.get(0)).startsWith(BROKEN + " # !!!WRONG!!!"));
    }
  }

  private ConfigManager<TestConfig> manager() throws IOException {
    Path dataFolder = folder.newFolder().toPath();
    return new ConfigManager<>(new TestPlatform(dataFolder), new ConfigLoader<>(), new ConfigPersister<>(), new StubMapper(), new ConfigCreator<>()) {};
  }

  public static class TestConfig extends Config<TestConfig> {
    transient boolean loaded;
    transient boolean unloaded;

    @Override
    public void onLoad() {
      loaded = true;
    }

    @Override
    public void onUnload() {
      unloaded = true;
    }
  }

  private static class StubMapper extends ConfigMapper<TestConfig> {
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
      return Optional.of("ok: true\n");
    }
  }

  private record TestPlatform(Path dataFolder, String name) implements ConfigPlatform {
    TestPlatform(Path dataFolder) {
      this(dataFolder, "test-" + UUID.randomUUID());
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
