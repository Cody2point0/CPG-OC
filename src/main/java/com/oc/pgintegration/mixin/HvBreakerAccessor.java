package com.oc.pgintegration.mixin;

// Mixin API
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// Create API
import net.createmod.catnip.animation.LerpedFloat;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

// Power Grid API
import org.patryk3211.powergrid.electricity.electricswitch.HvBreakerBlockEntity;

/**
 * Exposes internal breaker properties to the integration driver.
 */
@Mixin(value = HvBreakerBlockEntity.class, remap = false)
public interface HvBreakerAccessor {

    // Returns whether the breaker is closed.
    @Accessor("state")
    boolean cpgoc$getState();

    // Returns the mechanical spring charge.
    @Accessor("charge")
    LerpedFloat cpgoc$getCharge();

    // Returns the adjustable overcurrent trip setting.
    @Accessor("setting")
    ScrollValueBehaviour cpgoc$getSetting();
}