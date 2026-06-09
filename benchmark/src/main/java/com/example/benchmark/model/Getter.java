package com.example.benchmark.model;

import java.io.Serializable;

/**
 * Method Reference 用的 Getter 接口 — JDK 8 兼容。
 */
public interface Getter<T, R> extends Serializable {
    R get(T obj);
}
