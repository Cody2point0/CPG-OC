package com.oc.pgintegration.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.createmod.catnip.animation.LerpedFloat;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import org.patryk3211.powergrid.electricity.electricswitch.HvBreakerBlockEntity;
import org.patryk3211.powergrid.electricity.sim.SwitchedWire;

@Mixin(value = HvBreakerBlockEntity.class, remap = false)
public interface HvBreakerAccessor {

    // Breaker contact state.
    @Accessor("state")
    boolean cpgoc$getState();

    // Mechanical spring charge.
    @Accessor("charge")
    LerpedFloat cpgoc$getCharge();

    // Configured trip current.
    @Accessor("setting")
    ScrollValueBehaviour cpgoc$getSetting();

    // Internal electrical simulation wire.
    @Accessor("wire")
    SwitchedWire cpgoc$getWire();
}