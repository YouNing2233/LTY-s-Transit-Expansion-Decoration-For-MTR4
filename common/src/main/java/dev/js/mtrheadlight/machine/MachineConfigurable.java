
package dev.js.mtrheadlight.machine;

public interface MachineConfigurable {

    MachineConfig machineConfig();

    void applyMachineConfig(MachineConfig config);

    default boolean machineConfigured() {
        return false;
    }

    default void applyMachineMode(final int mode) {
    }
}
