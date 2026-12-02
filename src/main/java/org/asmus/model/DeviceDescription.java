package org.asmus.model;

import java.util.Map;

/**
 * Self-description of an input driver: device name, OS device path (if connected), and an ordered
 * map of every {@link InputControl} it exposes to its raw hardware code (e.g. MIDI {@code 0x5f} /
 * {@code 0x2e:cw} or SDL {@code b0} / {@code a0}).
 */
public record DeviceDescription(String deviceName, String devicePath, Map<InputControl, String> controlCodes) {
}
