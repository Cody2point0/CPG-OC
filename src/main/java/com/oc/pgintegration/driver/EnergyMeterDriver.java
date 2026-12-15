package com.oc.pgintegration.driver;

import li.cil.oc.api.Network;
import li.cil.oc.api.driver.NamedBlock;
import li.cil.oc.api.machine.Arguments;
import li.cil.oc.api.machine.Callback;
import li.cil.oc.api.machine.Context;
import li.cil.oc.api.network.ManagedEnvironment;
import li.cil.oc.api.network.Visibility;
import li.cil.oc.api.prefab.AbstractManagedEnvironment;
import li.cil.oc.api.prefab.DriverSidedBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import org.patryk3211.powergrid.electricity.gauge.EnergyMeterBlockEntity;

import com.oc.pgintegration.mixin.EnergyMeterAccessor;

public class EnergyMeterDriver extends DriverSidedBlockEntity {

    @Override
    public Class<?> getBlockEntityClass() {
        return EnergyMeterBlockEntity.class;
    }

    @Override
    public ManagedEnvironment createEnvironment(
            Level level, BlockPos pos, Direction side) {

        if (level.getBlockEntity(pos) instanceof EnergyMeterBlockEntity meter) {
            return new Environment(meter);
        }

        return null;
    }

    public static class Environment extends AbstractManagedEnvironment
            implements NamedBlock {

        private final EnergyMeterBlockEntity meter;
        private final EnergyMeterAccessor accessor;

        public Environment(EnergyMeterBlockEntity meter) {
            this.meter = meter;
            this.accessor = (EnergyMeterAccessor) meter;

            setNode(Network.newNode(this, Visibility.Network)
                    .withComponent("pg_energy_meter")
                    .create());
        }

        @Override
        public String preferredName() {
            return "pg_energy_meter";
        }

        @Override
        public int priority() {
            return 10;
        }

        // Read the native energy counter without rounding.
        @Callback(doc = "function():number -- Returns accumulated energy in the configured unit.")
        public Object[] getEnergy(Context context, Arguments args) {
            return new Object[]{meter.getEnergy()};
        }

        // Identify the currently configured measurement unit.
        @Callback(doc = "function():string -- Returns Wh or kWh.")
        public Object[] getUnit(Context context, Arguments args) {
            return new Object[]{
                accessor.cpgoc$isPrecise() ? "Wh" : "kWh"
            };
        }

        // Reset using Power Grid's native reset method.
        @Callback(doc = "function() -- Resets the accumulated energy counter.")
        public Object[] resetEnergy(Context context, Arguments args) {
            meter.zero();
            return new Object[]{};
        }
    }
}