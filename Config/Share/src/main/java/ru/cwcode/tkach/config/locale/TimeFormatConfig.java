package ru.cwcode.tkach.config.locale;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import ru.cwcode.tkach.config.base.ConfigPlatform;
import ru.cwcode.tkach.config.jackson.yaml.YmlConfig;
import ru.cwcode.tkach.config.jackson.yaml.YmlConfigManager;
import ru.cwcode.tkach.locale.time.TimeFormat;

import java.util.List;

/**
 * {@code TimeFormat.yml} of the CWConfig plugin: unit names and templates of duration and time
 * placeholders for every plugin on the server.
 */
public class TimeFormatConfig extends YmlConfig {
  public static final String NAME = "TimeFormat";

  @JsonUnwrapped
  TimeFormat format = new TimeFormat();

  public static TimeFormatConfig load(ConfigPlatform platform) {
    return new YmlConfigManager(platform).load(NAME, TimeFormatConfig.class);
  }

  @Override
  public void onLoad() {
    TimeFormat.setCurrent(format);
  }

  @Override
  public void validate(List<String> problems) {
    checkForms("days", format.getDays().getForms(), problems);
    checkForms("hours", format.getHours().getForms(), problems);
    checkForms("minutes", format.getMinutes().getForms(), problems);
    checkForms("seconds", format.getSeconds().getForms(), problems);
  }

  private static void checkForms(String unit, List<String> forms, List<String> problems) {
    if (forms == null || forms.isEmpty() || forms.size() > 3) {
      problems.add(unit + ".forms: expected 1-3 word forms (3 for Russian: час, часа, часов)");
    }
  }

  public TimeFormat getFormat() {
    return format;
  }
}
