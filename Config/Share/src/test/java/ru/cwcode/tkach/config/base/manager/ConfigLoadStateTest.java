package ru.cwcode.tkach.config.base.manager;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.cwcode.tkach.config.base.data.ConfigLoadState;
import ru.cwcode.tkach.config.base.data.ConfigLoadStatus;
import ru.cwcode.tkach.config.base.manager.ConfigTestFixtures.ReadOnlyConfig;
import ru.cwcode.tkach.config.base.manager.ConfigTestFixtures.TestConfig;
import ru.cwcode.tkach.config.base.manager.ConfigTestFixtures.TestPlatform;
import ru.cwcode.tkach.config.base.manager.ConfigTestFixtures.ThrowingValidationConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static ru.cwcode.tkach.config.base.manager.ConfigTestFixtures.BROKEN;
import static ru.cwcode.tkach.config.base.manager.ConfigTestFixtures.SAVED;

public class ConfigLoadStateTest {
  /** Present on every OS the tests run on, so the placeholder always resolves. */
  private static final String RESOLVED_ENV = "${PATH}";

  @Rule
  public TemporaryFolder folder = new TemporaryFolder();

  @Test
  public void missingFileIsCreated() throws IOException {
    ConfigManager<TestConfig> manager = manager();

    load(manager, "Main", TestConfig.class);

    assertEquals(ConfigLoadStatus.CREATED, state(manager, "Main").status());
    assertTrue(state(manager, "Main").isHealthy());
  }

  @Test
  public void brokenFileFallsBackWithErrorAndBackup() throws IOException {
    ConfigManager<TestConfig> manager = manager();
    write(manager, "Main", BROKEN);

    load(manager, "Main", TestConfig.class);

    ConfigLoadState state = state(manager, "Main");
    assertEquals(ConfigLoadStatus.FALLBACK, state.status());
    assertEquals(1, state.error().line());
    assertTrue(Files.exists(state.backup()));
    assertFalse(state.isHealthy());
    assertTrue(manager.getLoadStates().contains(state));
  }

  @Test
  public void unreadableFileFallsBackAndKeepsBytesInBackup() throws IOException {
    ConfigManager<TestConfig> manager = manager();
    byte[] notUtf8 = {'a', ':', ' ', (byte) 0xC3, (byte) 0x28};
    Path path = manager.getPath("Main");
    Files.createDirectories(path.getParent());
    Files.write(path, notUtf8);

    load(manager, "Main", TestConfig.class);

    ConfigLoadState state = state(manager, "Main");
    assertEquals(ConfigLoadStatus.FALLBACK, state.status());
    assertTrue(state.error().message().startsWith("Cannot read file"));
    assertArrayEquals(notUtf8, Files.readAllBytes(state.backup()));
  }

  @Test
  public void successfulReloadClearsFallback() throws IOException {
    ConfigManager<TestConfig> manager = manager();
    write(manager, "Main", BROKEN);
    load(manager, "Main", TestConfig.class);

    write(manager, "Main", "fixed: true");
    load(manager, "Main", TestConfig.class);

    ConfigLoadState state = state(manager, "Main");
    assertEquals(ConfigLoadStatus.READ, state.status());
    assertNull(state.error());
    assertNull(state.backup());
  }

  @Test
  public void validationProblemsAreKeptButDoNotBlock() throws IOException {
    ConfigManager<TestConfig> manager = manager();
    TestConfig config = new TestConfig();
    config.problemsToReport = List.of("radius must be positive", "unknown icon 'x'");

    manager.updateConfig("Main", config);

    ConfigLoadState state = state(manager, "Main");
    assertEquals(ConfigLoadStatus.READ, state.status());
    assertEquals(config.problemsToReport, state.problems());
    assertTrue(manager.findConfig("Main").isPresent());
    List<String> warnings = ((TestPlatform) manager.platform()).warnings();
    assertEquals(1, warnings.size());
    assertTrue(warnings.get(0), warnings.get(0).contains("Main") && warnings.get(0).contains("radius must be positive"));
  }

  @Test
  public void throwingValidationBecomesAProblem() throws IOException {
    ConfigManager<TestConfig> manager = manager();

    manager.updateConfig("Main", new ThrowingValidationConfig());

    List<String> problems = state(manager, "Main").problems();
    assertEquals(1, problems.size());
    assertTrue(problems.get(0), problems.get(0).contains("no data"));
  }

  @Test
  public void readOnlyConfigIsNeverWrittenOverItsFile() throws IOException {
    ConfigManager<TestConfig> manager = manager();
    write(manager, "Main", "hand: edited");
    ReadOnlyConfig config = load(manager, "Main", ReadOnlyConfig.class);

    assertFalse(manager.canSave(config));
    manager.save(config, options -> options.silent(true));
    manager.saveAll(options -> options.silent(true));

    assertEquals("hand: edited", Files.readString(manager.getPath("Main")));
  }

  @Test
  public void readOnlyConfigMayWriteItsDefaultsOnce() throws IOException {
    ConfigManager<TestConfig> manager = manager();
    ReadOnlyConfig config = load(manager, "Main", ReadOnlyConfig.class);

    assertTrue(manager.canSave(config));
    manager.saveAll(options -> options.silent(true));

    assertEquals(SAVED, Files.readString(manager.getPath("Main")));
    assertFalse(manager.canSave(config));
  }

  @Test
  public void brokenReadOnlyFileIsNotReplacedWithDefaults() throws IOException {
    ConfigManager<TestConfig> manager = manager();
    write(manager, "Main", BROKEN);

    load(manager, "Main", ReadOnlyConfig.class);

    assertEquals(BROKEN, Files.readString(manager.getPath("Main")));
  }

  @Test
  public void environmentPlaceholdersProtectTheFileAcrossReplacements() throws IOException {
    ConfigManager<TestConfig> manager = manager();
    write(manager, "Main", "secret: " + RESOLVED_ENV);
    TestConfig config = load(manager, "Main", TestConfig.class);

    assertTrue(state(manager, "Main").environmentSubstituted());
    assertTrue(manager.isReadOnly(config));

    TestConfig fromWebEditor = new TestConfig();
    manager.updateConfig("Main", fromWebEditor);
    manager.saveAll(options -> options.silent(true));

    assertSame("the web editor's instance is copied into the installed one", config, manager.findConfig("Main").orElseThrow());
    assertTrue(manager.isReadOnly(config));
    assertEquals("secret: " + RESOLVED_ENV, Files.readString(manager.getPath("Main")));
  }

  @Test
  public void unresolvedPlaceholderDoesNotProtect() throws IOException {
    ConfigManager<TestConfig> manager = manager();
    write(manager, "Main", "secret: ${CWCONFIG_TEST_SURELY_UNSET_VARIABLE}");

    TestConfig config = load(manager, "Main", TestConfig.class);

    assertFalse(manager.isReadOnly(config));
  }

  private ConfigManager<TestConfig> manager() throws IOException {
    return ConfigTestFixtures.manager(folder.newFolder().toPath());
  }

  private static <V extends TestConfig> V load(ConfigManager<TestConfig> manager, String name, Class<V> type) {
    V config = manager.load(name, type, options -> options.silent(true));
    assertNotNull(config);
    return config;
  }

  private static ConfigLoadState state(ConfigManager<TestConfig> manager, String name) {
    return manager.findLoadState(name).orElseThrow();
  }

  private static void write(ConfigManager<TestConfig> manager, String name, String content) throws IOException {
    Path path = manager.getPath(name);
    Files.createDirectories(path.getParent());
    Files.writeString(path, content);
  }
}
