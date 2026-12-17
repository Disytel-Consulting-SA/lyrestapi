package org.libertya.api.repository;

/** Contenido binario independiente del mecanismo de persistencia. */
public final class BinaryContent {
    public final String name;
    public final byte[] data;

    public BinaryContent(String name, byte[] data) {
        this.name = name;
        this.data = data;
    }
}
