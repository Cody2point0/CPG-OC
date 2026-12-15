package com.oc.pgintegration.driver;

// OpenComputers API
import li.cil.oc.api.Network;
import li.cil.oc.api.machine.Arguments;
import li.cil.oc.api.machine.Callback;
import li.cil.oc.api.machine.Context;
import li.cil.oc.api.network.ManagedEnvironment;
import li.cil.oc.api.network.Visibility;
import li.cil.oc.api.prefab.AbstractManagedEnvironment;
import li.cil.oc.api.prefab.DriverSidedBlockEntity;
import li.cil.oc.api.driver.NamedBlock;

// Minecraft API
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

// Power Grid API
import org.patryk3211.powergrid.equipment.thermometer.ThermometerBlockEntity;

/**
 * Allows OpenComputers to interface with Power Grid thermometers
 * through an adjacent OpenComputers adapter.
 */
public class ThermometerDriver extends DriverSidedBlockEntity {

    /**
     * Identifies the block entity supported by this driver.
     */
    @Override
    public Class<?> getBlockEntityClass() {
        return ThermometerBlockEntity.class;
    }

    /**
     * Creates an OpenComputers component environment
     * for a compatible thermometer.
     */
    @Override
    public ManagedEnvironment createEnvironment(
            Level level, BlockPos pos, Direction side) {

        // Verify that the target block is a Power Grid thermometer.
        if (level.getBlockEntity(pos) instanceof ThermometerBlockEntity thermometer) {
            return new Environment(thermometer);
        }

        // Unsupported block.
        return null;
    }

    /**
     * Represents an individual thermometer on the OC network.
     * Contains the methods exposed to Lua programs.
     */
    public static class Environment extends AbstractManagedEnvironment implements NamedBlock {

        // Reference to the physical Power Grid thermometer.
        private final ThermometerBlockEntity thermometer;

        /**
         * Constructor: initializes the environment and network node.
         */
        public Environment(ThermometerBlockEntity thermometer) {
            this.thermometer = thermometer;

            // Create a network-visible component.
            setNode(Network.newNode(this, Visibility.Network)
                    .withComponent("pg_thermometer")
                    .create());
        }

        /**
         * Specifies the preferred OpenComputers component name.
         */
        @Override
        public String preferredName() {
            return "pg_thermometer";
        }

        /**
         * Determines component naming priority.
         */
        @Override
        public int priority() {
            return 10;
        }

        // ---------------------------------------------------------
        // Lua callbacks
        // ---------------------------------------------------------

        /**
         * Returns the current measured temperature.
         * Falls back to ambient temperature if no thermal block
         * is attached to the thermometer.
         */
        @Callback(doc = "function():number -- Returns the measured temperature.")
        public Object[] getTemperature(Context context, Arguments args) {
            return new Object[]{thermometer.temperature()};
        }

        /**
         * Returns the highest recorded temperature.
         */
        @Callback(doc = "function():number -- Returns the maximum recorded temperature.")
        public Object[] getMaxTemperature(Context context, Arguments args) {
            return new Object[]{thermometer.maxTemperature};
        }

        /**
         * Resets the recorded maximum to the current temperature.
         */
        @Callback(doc = "function() -- Resets the maximum recorded temperature.")
        public Object[] resetMaxTemperature(Context context, Arguments args) {
            thermometer.resetMax();
            return new Object[]{};
        }
    }
}