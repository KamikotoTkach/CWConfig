package ru.cwcode.tkach.config.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.Test;
import ru.cwcode.tkach.config.jackson.ConfigMappers;
import ru.cwcode.tkach.config.repository.index.GroupIndex;
import ru.cwcode.tkach.config.repository.index.UniqueIndex;
import ru.cwcode.tkach.config.repository.yml.YmlRepository;

import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

public class YmlRepositoryIndexTest {
  private static final String FILE = """
      entries:
      - id: a
        name: Alpha
        group: red
      - id: b
        name: Beta
        group: blue
      - id: c
        name: Gamma
        group: red
      """;

  private final ObjectMapper mapper = ConfigMappers.yaml();

  @Test
  public void indexesAreBuiltFromTheFile() throws Exception {
    Quests quests = mapper.readValue(FILE, Quests.class);

    assertEquals("b", quests.byName.getOrNull("Beta").id());
    assertTrue(quests.byName.get("Delta").isEmpty());
    assertEquals(List.of("a", "c"), quests.byGroup.get("red").stream().map(Quest::id).toList());
    assertEquals(List.of(), quests.byGroup.get("green"));
  }

  @Test
  public void putAndRemoveResetIndexes() throws Exception {
    Quests quests = mapper.readValue(FILE, Quests.class);
    assertEquals(2, quests.byGroup.get("red").size());

    quests.put(new Quest("d", "Delta", "red"));
    quests.remove("a");

    assertEquals("d", quests.byName.getOrNull("Delta").id());
    assertNull(quests.byName.getOrNull("Alpha"));
    assertEquals(List.of("c", "d"), quests.byGroup.get("red").stream().map(Quest::id).toList());
  }

  @Test
  public void indexesAreNotWritten() throws Exception {
    Quests quests = mapper.readValue(FILE, Quests.class);
    quests.byName.keys();

    String written = mapper.writeValueAsString(quests);

    assertFalse(written, written.contains("byName"));
    assertFalse(written, written.contains("byGroup"));
  }

  @Test
  public void mapIsAReadOnlyLiveView() throws Exception {
    Quests quests = mapper.readValue(FILE, Quests.class);
    Map<String, Quest> map = quests.map();

    quests.put(new Quest("d", "Delta", "green"));

    assertSame(map, quests.map());
    assertTrue(map.containsKey("d"));
    assertThrows(UnsupportedOperationException.class, () -> map.remove("a"));
  }

  public record Quest(String id, String name, String group) implements RepositoryEntry<String> {
    @Override
    public String getKey() {
      return id;
    }
  }

  public static class Quests extends YmlRepository<String, Quest> {
    final transient UniqueIndex<String, Quest> byName = uniqueIndex(Quest::name);
    final transient GroupIndex<String, Quest> byGroup = groupIndex(Quest::group);
  }
}
