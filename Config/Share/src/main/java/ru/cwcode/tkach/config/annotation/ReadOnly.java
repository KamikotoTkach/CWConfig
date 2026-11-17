package ru.cwcode.tkach.config.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The file is edited by hand only: {@code saveAll}, {@code save} and {@code config save} never
 * overwrite it, and the web editor refuses edits. Writing the defaults when the file does not exist
 * yet stays allowed. Configs whose file uses {@code ${ENV}} placeholders are protected the same way
 * without the annotation.
 */
@Inherited
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface ReadOnly {
}
