package ru.cwcode.tkach.locale;

import org.junit.Test;

import java.util.*;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ConditionalLinesTest {
  @Test
  public void falseConditionDropsLineAndTrueOneKeepsItWithoutMarker() {
    Map<String, Object> raw = new HashMap<>();
    raw.put("locked", true);
    raw.put("owner", "");

    List<String> lines = Utils.applyConditions(Arrays.asList("title",
                                                             "<gray><if:locked>Закрыто",
                                                             "<if:owner>Владелец: <owner>",
                                                             "<if:!owner>Без владельца"), raw);

    assertEquals(Arrays.asList("title", "<gray>Закрыто", "Без владельца"), lines);
  }

  @Test
  public void allMarkersOfLineMustHold() {
    Map<String, Object> raw = new HashMap<>();
    raw.put("a", true);

    assertEquals(Collections.emptyList(), Utils.applyConditions(Collections.singletonList("<if:a><if:b>x"), raw));
  }

  @Test
  public void missingPlaceholderIsFalseAndNamesIgnoreCase() {
    Map<String, Object> raw = new HashMap<>();
    raw.put("hasrewards", Collections.singletonList("x"));

    assertEquals(Collections.singletonList("ok"), Utils.applyConditions(Arrays.asList("<if:HasRewards>ok", "<if:nothing>no"), raw));
  }

  @Test
  public void truthiness() {
    assertFalse(Utils.isTruthy(null));
    assertFalse(Utils.isTruthy(false));
    assertFalse(Utils.isTruthy(""));
    assertFalse(Utils.isTruthy(Collections.emptyList()));
    assertFalse(Utils.isTruthy(Optional.empty()));
    assertFalse(Utils.isTruthy("False"));
    assertTrue(Utils.isTruthy(0));
    assertTrue(Utils.isTruthy("x"));
  }
}
