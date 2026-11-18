package ru.cwcode.tkach.config.group;

import com.fasterxml.jackson.databind.Module;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.cwcode.tkach.config.base.ConfigPlatform;
import ru.cwcode.tkach.config.jackson.yaml.YmlConfig;
import ru.cwcode.tkach.config.jackson.yaml.YmlConfigManager;
import ru.cwcode.tkach.config.repository.index.UniqueIndex;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

public class ConfigGroupTest {
  private static final String SEP = File.separator;

  @Rule
  public TemporaryFolder folder = new TemporaryFolder();

  @Test
  public void readsTheFolderWithPrefixAndSubfoldersSkippingBackups() throws IOException {
    YmlConfigManager manager = manager();
    write(manager, "loot/preset-common", "id: common\n");
    write(manager, "loot/rare/preset-gold", "id: gold\n");
    write(manager, "loot/other", "id: other\n");
    write(manager, "loot/preset-old 2026-11-17 12-30-45.123", "id: legacy\n");
    write(manager, "backups/loot/preset-common 2026-11-18 10-00-00.000", "id: backup\n");

    ConfigGroup<Preset> group = manager.group("loot", Preset.class, g -> g.prefix("preset-"));

    assertEquals(Set.of("common", "rare" + SEP + "gold"), group.keys());
    assertEquals("gold", group.get("rare" + SEP + "gold").orElseThrow().id);
    assertSame(group.get("common").orElseThrow(), manager.findConfig("loot" + SEP + "preset-common").orElseThrow());
    assertTrue(manager.findConfig("loot" + SEP + "other").isEmpty());
    assertSame(group, manager.group("loot", Preset.class));
  }

  @Test
  public void groupReloadKeepsObjectsAddsAndDropsFiles() throws IOException {
    YmlConfigManager manager = manager();
    write(manager, "quests/a", "id: a\n");
    write(manager, "quests/b", "id: b\n");
    AtomicInteger reloads = new AtomicInteger();
    ConfigGroup<Preset> group = manager.group("quests", Preset.class, g -> g.onReload(reloads::incrementAndGet));
    Preset a = group.get("a").orElseThrow();

    write(manager, "quests/a", "id: a2\n");
    write(manager, "quests/c", "id: c\n");
    Files.delete(manager.getPath("quests" + SEP + "b"));
    int count = group.reload();

    assertEquals(2, count);
    assertSame(a, group.get("a").orElseThrow());
    assertEquals("a2", a.id);
    assertEquals(List.of("a2", "c"), group.all().stream().map(preset -> preset.id).toList());
    assertTrue(manager.findConfig("quests" + SEP + "b").isEmpty());
    assertTrue(manager.findLoadState("quests" + SEP + "b").isEmpty());
    assertEquals(2, reloads.get());
  }

  @Test
  public void reloadingOneMemberUpdatesIndexesAndListeners() throws IOException {
    YmlConfigManager manager = manager();
    write(manager, "quests/a", "id: first\n");
    AtomicInteger reloads = new AtomicInteger();
    ConfigGroup<Preset> group = manager.group("quests", Preset.class, g -> g.onReload(reloads::incrementAndGet));
    UniqueIndex<String, Preset> byId = group.uniqueIndex(preset -> preset.id);
    assertNotNull(byId.getOrNull("first"));

    write(manager, "quests/a", "id: second\n");
    Preset member = group.get("a").orElseThrow();
    assertTrue(manager.isReloadable(member));
    manager.load(member.name(), Preset.class, options -> options.silent(true));

    assertNull(byId.getOrNull("first"));
    assertSame(member, byId.getOrNull("second"));
    assertEquals(2, reloads.get());
  }

  @Test
  public void getOrCreateLoadsAMemberByKey() throws IOException {
    YmlConfigManager manager = manager();
    AtomicInteger reloads = new AtomicInteger();
    ConfigGroup<Preset> group = manager.group("loot", Preset.class, g -> g.prefix("preset-").onReload(reloads::incrementAndGet));
    assertTrue(group.keys().isEmpty());
    write(manager, "loot/preset-late", "id: late\n");

    Preset loaded = group.getOrCreate("late");

    assertEquals("late", loaded.id);
    assertSame(loaded, group.getOrCreate("late"));
    assertEquals(Set.of("late"), group.keys());
    assertEquals("loot" + SEP + "preset-late", loaded.name());
    assertEquals(2, reloads.get());
  }

  private YmlConfigManager manager() throws IOException {
    return new YmlConfigManager(new Platform("group-test-" + UUID.randomUUID(), folder.newFolder().toPath()));
  }

  private static void write(YmlConfigManager manager, String name, String yaml) throws IOException {
    Path path = manager.getPath(name.replace("/", SEP));
    Files.createDirectories(path.getParent());
    Files.writeString(path, yaml);
  }

  public static class Preset extends YmlConfig {
    String id = "default";

    @Override
    public String[] header() {
      return null;
    }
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
