package com.oc.pgintegration.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import org.patryk3211.powergrid.electricity.gauge.EnergyMeterBlockEntity;

@Mixin(value = EnergyMeterBlockEntity.class, remap = false)
public interface EnergyMeterAccessor {

    // True for Wh mode, false for kWh mode.
    @Accessor("measurementPrecision")
    boolean cpgoc$isPrecise();
}