package ru.cwcode.tkach.config.commands;

import ru.cwcode.commands.executor.CommonExecutor;
import ru.cwcode.tkach.config.base.manager.ConfigManager;

import static ru.cwcode.tkach.config.server.ServerPlatform.l10n;

/** {@code config group <folder> reload}: rereads the whole folder, picking up added and removed files. */
public class GroupReloadCommand extends CommonExecutor {
  private final ConfigManager<?> configManager;

  public GroupReloadCommand(ConfigManager<?> configManager) {
    this.configManager = configManager;
  }

  @Override
  public void executeForPlayer() {
    configManager.findGroup(argS(0)).ifPresent(group -> {
      int count = group.reload();
      sender.sendMessage(l10n.get("config.group.reloaded", group.directory(), count));
    });
  }
}
