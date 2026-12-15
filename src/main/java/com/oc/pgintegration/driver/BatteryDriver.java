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

import org.patryk3211.powergrid.electricity.battery.MultiBlockBatteryEntity;
import org.patryk3211.powergrid.electricity.base.ThermalBehaviour;

public class BatteryDriver extends DriverSidedBlockEntity {

    @Override
    public Class<?> getBlockEntityClass() {
        return MultiBlockBatteryEntity.class;
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        if (level.getBlockEntity(pos) instanceof MultiBlockBatteryEntity battery) {
            return new Environment(battery);
        }
        return null;
    }

    public static class Environment extends AbstractManagedEnvironment implements NamedBlock {

        private final MultiBlockBatteryEntity battery;

        public Environment(MultiBlockBatteryEntity battery) {
            this.battery = battery;
            setNode(Network.newNode(this, Visibility.Network)
                .withComponent("pg_battery").create());
        }

        @Override
        public String preferredName() {
            return "pg_battery";
        }

        @Override
        public int priority() {
            return 10;
        }

        // Resolve the current controller dynamically.
        private MultiBlockBatteryEntity getController() {
            if (battery.isRemoved()) {
                return null;
            }

            MultiBlockBatteryEntity controller = battery.getControllerBE();

            if (controller == null || controller.isRemoved()) {
                return null;
            }

            return controller;
        }

        // Total assembly capacity in joules.
        @Callback(doc = "function():number -- Returns total battery capacity in joules.")
        public Object[] getCapacity(Context context, Arguments args) {
            MultiBlockBatteryEntity controller = getController();

            if (controller == null) {
                return new Object[]{null, "Battery controller unavailable"};
            }

            return new Object[]{controller.getCapacity()};
        }

        // Total stored energy in joules.
        @Callback(doc = "function():number -- Returns stored energy in joules.")
        public Object[] getStoredEnergy(Context context, Arguments args) {
            MultiBlockBatteryEntity controller = getController();

            if (controller == null) {
                return new Object[]{null, "Battery controller unavailable"};
            }

            return new Object[]{controller.getEnergy()};
        }

        // Charge percentage from 0 to 100.
        @Callback(doc = "function():number -- Returns battery charge percentage from 0 to 100.")
        public Object[] getChargePercent(Context context, Arguments args) {
            MultiBlockBatteryEntity controller = getController();

            if (controller == null) {
                return new Object[]{null, "Battery controller unavailable"};
            }

            double capacity = controller.getCapacity();

            if (capacity <= 0 || !Double.isFinite(capacity)) {
                return new Object[]{null, "Invalid battery capacity"};
            }

            return new Object[]{controller.getEnergy() / capacity * 100.0};
        }

        // Positive power indicates discharge; negative indicates charging.
        @Callback(doc = "function():number -- Returns power in watts. Positive is discharging, negative is charging.")
        public Object[] getPower(Context context, Arguments args) {
            MultiBlockBatteryEntity controller = getController();

            if (controller == null) {
                return new Object[]{null, "Battery controller unavailable"};
            }

            try {
                return new Object[]{controller.calculatePower()};
            } catch (NullPointerException exception) {
                return new Object[]{null, "Electrical simulation unavailable"};
            }
        }

        // Number of blocks in the battery assembly.
        @Callback(doc = "function():number -- Returns the number of blocks in the battery assembly.")
        public Object[] getSize(Context context, Arguments args) {
            MultiBlockBatteryEntity controller = getController();

            if (controller == null) {
                return new Object[]{null, "Battery controller unavailable"};
            }

            return new Object[]{controller.getSize()};
        }

        // Identify battery tier using capacity per individual block.
        @Callback(doc = "function():string -- Returns the battery type: basic, small, medium, highVoltage, substation, or unknown.")
        public Object[] getType(Context context, Arguments args) {
            MultiBlockBatteryEntity controller = getController();

            if (controller == null) {
                return new Object[]{null, "Battery controller unavailable"};
            }

            double unitCapacity = controller.getCapacity() / controller.getSize();

            if (!Double.isFinite(unitCapacity) || unitCapacity <= 0) {
                return new Object[]{null, "Invalid battery capacity"};
            }

            long capacity = Math.round(unitCapacity);

            String type;

            if (capacity == 432_000L) {
                type = "basic";
            } else if (capacity == 3_600_000L) {
                type = "small";
            } else if (capacity == 18_000_000L) {
                type = "medium";
            } else if (capacity == 90_000_000L) {
                type = "highVoltage";
            } else if (capacity == 450_000_000L) {
                type = "substation";
            } else {
                type = "unknown";
            }

            return new Object[]{type};
        }

        // Read the shared thermal state of the battery assembly.
        @Callback(doc = "function():number -- Returns battery temperature in degrees Celsius.")
        public Object[] getTemperature(Context context, Arguments args) {
            MultiBlockBatteryEntity controller = getController();

            if (controller == null) {
                return new Object[]{null, "Battery controller unavailable"};
            }

            ThermalBehaviour thermal = controller.getBehaviour(ThermalBehaviour.TYPE);

            if (thermal == null) {
                return new Object[]{null, "Thermal simulation unavailable"};
            }

            return new Object[]{thermal.getTemperature()};
        }
    }
}