package com.rollcall.model;

import java.io.Serializable;

/**
 * Marker and contract for entities persisted to character or byte streams.
 */
public interface Persistable extends Serializable {
    String serializeLine();
}
