package ru.cwcode.tkach.config.commands;

import ru.cwcode.commands.Argument;
import ru.cwcode.commands.api.Sender;
import ru.cwcode.tkach.config.base.manager.ConfigManager;
import ru.cwcode.tkach.config.group.ConfigGroup;

import java.util.Collection;

import static ru.cwcode.tkach.config.server.ServerPlatform.l10n;

/** The folder of a {@link ConfigGroup} of the manager. */
public class GroupArg extends Argument {
  private final ConfigManager<?> configManager;

  public GroupArg(ConfigManager<?> configManager) {
    this.configManager = configManager;
  }

  @Override
  public boolean valid(String raw) {
    return configManager.findGroup(raw).isPresent();
  }

  @Override
  public Collection<String> completions(Sender sender) {
    return configManager.getGroups().stream().map(ConfigGroup::directory).toList();
  }

  @Override
  public String argumentName() {
    return l10n.get("config.argument.group");
  }
}
