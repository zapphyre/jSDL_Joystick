package org.asmus.service;

/**
 * A self-contained hardware input driver that discovers, hooks onto, and reads a single device family
 * (e.g. Linux joysticks via {@link JoyWorker} or Loupedeck+ via {@link LoupedeckWorker}).
 */
public interface DeviceDriver extends InputWorker, AutoCloseable {

    /** Begins watching/reading hardware and returns a teardown handle. */
    Runnable start();

    @Override
    void close();
}
