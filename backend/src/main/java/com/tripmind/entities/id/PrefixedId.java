package com.tripmind.entities.id;

import org.hibernate.annotations.IdGeneratorType;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Sinh khoá chính chuỗi có tiền tố và số thứ tự từ PostgreSQL sequence
 * (ví dụ: {@code USER0000001}, {@code TRIP0000001}).
 */
@IdGeneratorType(PrefixedSequenceGenerator.class)
@Target({ElementType.FIELD, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface PrefixedId {
    String prefix();
    String sequence();
}
