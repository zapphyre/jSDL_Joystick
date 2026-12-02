package org.asmus.service;

import org.asmus.model.DeviceDescription;

/**
 * A self-contained hardware input driver that discovers, hooks onto, reads, and describes a single
 * device family (e.g. Linux joysticks via {@link JoyWorker} or Loupedeck+ via {@link LoupedeckWorker}).
 */
public interface DeviceDriver extends InputWorker, AutoCloseable {

    /** Begins watching/reading hardware and returns a teardown handle. */
    Runnable start();

    /** Describes the device and maps every supported {@link org.asmus.model.InputControl} to its raw hardware code. */
    DeviceDescription describeSelf();

    @Override
    void close();
}
