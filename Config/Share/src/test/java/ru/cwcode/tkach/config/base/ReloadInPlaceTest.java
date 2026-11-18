package ru.cwcode.tkach.config.base;

import com.fasterxml.jackson.databind.Module;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.cwcode.tkach.config.base.data.ConfigLoadState;
import ru.cwcode.tkach.config.jackson.yaml.YmlConfig;
import ru.cwcode.tkach.config.jackson.yaml.YmlConfigManager;
import ru.cwcode.tkach.config.repository.RepositoryEntry;
import ru.cwcode.tkach.config.repository.index.UniqueIndex;
import ru.cwcode.tkach.config.repository.yml.YmlRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

public class ReloadInPlaceTest {
  @Rule
  public TemporaryFolder folder = new TemporaryFolder();

  @Test
  public void reloadKeepsTheObjectAndShowsNewValues() throws IOException {
    YmlConfigManager manager = manager();
    write(manager, "Levels", "expPerLevel: [100, 200]\n");
    List<YmlConfig[]> replaced = new ArrayList<>();
    manager.addReplaceListener((previous, current) -> replaced.add(new YmlConfig[]{previous, current}));

    Levels held = load(manager, "Levels", Levels.class);
    held.cache = "stale";
    write(manager, "Levels", "expPerLevel: [100, 200, 400]\n");
    Levels reloaded = load(manager, "Levels", Levels.class);

    assertSame(held, reloaded);
    assertSame(held, manager.findConfig("Levels").orElseThrow());
    assertEquals(List.of(100, 200, 400), held.expPerLevel);
    assertNull("transient fields start over like in a new object", held.cache);
    assertEquals(1, replaced.size());
    assertSame(held, replaced.get(0)[0]);
    assertSame(held, replaced.get(0)[1]);
    assertEquals("Levels", held.name());
  }

  @Test
  public void derivedValueIsLazyAndDroppedOnEveryLoad() throws IOException {
    YmlConfigManager manager = manager();
    write(manager, "Levels", "expPerLevel: [100, 200]\n");
    Levels levels = load(manager, "Levels", Levels.class);
    assertEquals(0, levels.computations.get());

    assertEquals(300, (int) levels.total.get());
    assertEquals(300, (int) levels.total.get());
    assertEquals(1, levels.computations.get());

    write(manager, "Levels", "expPerLevel: [1, 2]\n");
    load(manager, "Levels", Levels.class);

    assertEquals("the holder reads the installed object's fields", 3, (int) levels.total.get());
  }

  @Test
  public void failingEagerValueIsALoadProblem() throws IOException {
    YmlConfigManager manager = manager();
    write(manager, "Eager", "divisor: 0\n");

    Eager eager = load(manager, "Eager", Eager.class);

    ConfigLoadState state = manager.findLoadState("Eager").orElseThrow();
    assertEquals(1, state.problems().size());
    assertTrue(state.problems().get(0), state.problems().get(0).contains("ArithmeticException"));
    assertThrows(ArithmeticException.class, eager.ratio::get);
  }

  @Test
  public void anotherClassUnderTheNameIsReplaced() throws IOException {
    YmlConfigManager manager = manager();
    Levels first = load(manager, "Levels", Levels.class);
    Levels other = new Levels() {};

    manager.updateConfig("Levels", other);

    assertSame(other, manager.findConfig("Levels").orElseThrow());
    assertNotSame(first, other);
  }

  @Test
  public void repositoryIndexesFollowTheReloadedEntries() throws IOException {
    YmlConfigManager manager = manager();
    write(manager, "Quests", "entries:\n- id: a\n  name: Alpha\n");
    Quests quests = load(manager, "Quests", Quests.class);
    assertEquals("a", quests.byName.getOrNull("Alpha").id());

    write(manager, "Quests", "entries:\n- id: b\n  name: Beta\n");
    load(manager, "Quests", Quests.class);

    assertNull(quests.byName.getOrNull("Alpha"));
    assertEquals("b", quests.byName.getOrNull("Beta").id());
    quests.put(new Quest("c", "Gamma"));
    assertEquals("c", quests.byName.getOrNull("Gamma").id());
    assertTrue(quests.map().containsKey("c"));
  }

  private YmlConfigManager manager() throws IOException {
    return new YmlConfigManager(new Platform("reload-test-" + UUID.randomUUID(), folder.newFolder().toPath()));
  }

  private static <V extends YmlConfig> V load(YmlConfigManager manager, String name, Class<V> type) {
    return manager.load(name, type, options -> options.silent(true));
  }

  private static void write(YmlConfigManager manager, String name, String yaml) throws IOException {
    Path path = manager.getPath(name);
    Files.createDirectories(path.getParent());
    Files.writeString(path, yaml);
  }

  public static class Levels extends YmlConfig {
    List<Integer> expPerLevel = List.of(100);
    transient String cache;
    final transient AtomicInteger computations = new AtomicInteger();
    final transient Derived<Integer> total = derived(() -> {
      computations.incrementAndGet();
      return expPerLevel.stream().mapToInt(Integer::intValue).sum();
    });
  }

  public static class Eager extends YmlConfig {
    int divisor = 1;
    final transient Derived<Integer> ratio = derived(() -> 100 / divisor).eager();
  }

  public record Quest(String id, String name) implements RepositoryEntry<String> {
    @Override
    public String getKey() {
      return id;
    }
  }

  public static class Quests extends YmlRepository<String, Quest> {
    final transient UniqueIndex<String, Quest> byName = uniqueIndex(Quest::name);
  }

  private record Platform(String name, Path dataFolder) implements ConfigPlatform {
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
