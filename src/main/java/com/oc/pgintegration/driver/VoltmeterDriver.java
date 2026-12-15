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
import org.patryk3211.powergrid.electricity.gauge.VoltageGaugeBlockEntity;

/**
 * Allows OpenComputers to interface with Power Grid ammeters
 * through an adjacent OpenComputers adapter.
 */
public class VoltmeterDriver extends DriverSidedBlockEntity {

    /**
     * Identifies the block entity supported by this driver.
     * OpenComputers uses this to recognize compatible blocks.
     */
    @Override
    public Class<?> getBlockEntityClass() {
        return VoltageGaugeBlockEntity.class;
    }

    /**
     * Creates an OpenComputers component environment for
     * a compatible ammeter at the specified block position.
     */
    @Override
    public ManagedEnvironment createEnvironment(
            Level level, BlockPos pos, Direction side) {

        // Verify that the target block is a Power Grid ammeter.
        if (level.getBlockEntity(pos) instanceof VoltageGaugeBlockEntity gauge) {
            return new Environment(gauge);
        }

        // The target block is not supported by this driver.
        return null;
    }

    /**
     * Represents an individual ammeter on the OpenComputers network.
     * Contains the methods exposed to Lua programs.
     */
    public static class Environment extends AbstractManagedEnvironment implements NamedBlock {

        // Reference to the physical Power Grid ammeter.
        private final VoltageGaugeBlockEntity gauge;

        /**
         * Initializes the component environment and its network node. this is the constructor!
         */
        public Environment(VoltageGaugeBlockEntity gauge) {
            this.gauge = gauge;

            // Create a network-visible component named pg_voltmeter.
            setNode(Network.newNode(this, Visibility.Network)
                    .withComponent("pg_voltmeter")
                    .create());
        }

        /**
         * Specifies the preferred OpenComputers component name.
         */
        @Override
        public String preferredName() {
            return "pg_voltmeter";
        }

        /**
         * Determines naming priority when multiple drivers
         * provide names for the same block.
         */
        @Override
        public int priority() {
            return 10;
        }        


        // ---------------------------------------------------------
        // Lua callbacks
        // ---------------------------------------------------------

        /**
         * Returns the signed voltage measured by the ammeter.
         *
         * Positive and negative values indicate voltage direction.
         * The returned value is expressed in volts (V).
         *
         * Lua: component.pg_voltmeter.getVoltage()
         */
        @Callback(doc = "function():number -- Returns signed voltage in volts.")
        public Object[] getVoltage(Context context, Arguments args) {

            // Retrieve the native Power Grid measurement.
            double voltage = gauge.getValue();

            // Return the measurement to the Lua program.
            return new Object[]{voltage};
        }
    }
}