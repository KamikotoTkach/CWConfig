package ru.cwcode.tkach.locale.time;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** How one time unit is written: the abbreviation and the word forms for {@link ru.cwcode.tkach.locale.Plural}. */
public class UnitNames {
  String abbreviation = "";
  List<String> forms = new ArrayList<>();

  public UnitNames() {
  }

  public UnitNames(String abbreviation, String... forms) {
    this.abbreviation = abbreviation;
    this.forms = new ArrayList<>(Arrays.asList(forms));
  }

  public String getAbbreviation() {
    return abbreviation;
  }

  public List<String> getForms() {
    return forms;
  }
}
