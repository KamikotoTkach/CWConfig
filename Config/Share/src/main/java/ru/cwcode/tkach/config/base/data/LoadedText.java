package ru.cwcode.tkach.config.base.data;

/**
 * @param raw       the file as it is on disk
 * @param processed after loader preprocessors ({@code ${ENV}} substitution and others)
 */
public record LoadedText(String raw, String processed) {
}
