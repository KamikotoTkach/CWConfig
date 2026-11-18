package ru.cwcode.tkach.config.base.manager;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.cwcode.tkach.config.base.manager.ConfigTestFixtures.TestConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static ru.cwcode.tkach.config.base.manager.ConfigTestFixtures.BROKEN;

public class ConfigReplaceTest {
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
  public void reloadKeepsInstalledInstanceAndNotifiesAfterOnLoad() throws IOException {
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
    manager.updateConfig("Main", first);

    assertEquals(1, replaced.size());
    assertSame(first, replaced.get(0)[0]);
    assertSame(first, replaced.get(0)[1]);
    assertSame(first, manager.findConfig("Main").orElseThrow());
  }

  @Test
  public void anotherClassReplacesTheObject() throws IOException {
    ConfigManager<TestConfig> manager = manager();
    TestConfig first = new TestConfig();
    TestConfig other = new ConfigTestFixtures.ReadOnlyConfig();
    List<TestConfig[]> replaced = new ArrayList<>();
    manager.addReplaceListener((previous, current) -> replaced.add(new TestConfig[]{previous, current}));

    manager.updateConfig("Main", first);
    manager.updateConfig("Main", other);

    assertSame(first, replaced.get(0)[0]);
    assertSame(other, replaced.get(0)[1]);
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

    assertNotNull(config);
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
    return ConfigTestFixtures.manager(folder.newFolder().toPath());
  }
}
