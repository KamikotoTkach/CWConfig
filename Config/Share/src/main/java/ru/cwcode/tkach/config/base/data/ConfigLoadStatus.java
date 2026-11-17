package ru.cwcode.tkach.config.base.data;

public enum ConfigLoadStatus {
  /** The file was read and mapped. Replacements from the web editor and fetch count as read too. */
  READ,
  /** There was no file; the instance holds defaults. */
  CREATED,
  /** The file could not be mapped; the instance holds defaults and the file was copied to backups. */
  FALLBACK
}
