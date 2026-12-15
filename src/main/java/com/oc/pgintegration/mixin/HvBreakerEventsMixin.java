package com.oc.pgintegration.mixin;

// Java utilities
import java.util.Set;
import java.util.Collections;
import java.util.WeakHashMap;

// Mixin API
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Create API
import net.createmod.catnip.animation.LerpedFloat;

// Power Grid API
import org.patryk3211.powergrid.electricity.electricswitch.HvBreakerBlockEntity;

// Integration API
import com.oc.pgintegration.api.BreakerEvents;

@Mixin(value = HvBreakerBlockEntity.class, remap = false)
public abstract class HvBreakerEventsMixin implements BreakerEvents {

    // Native breaker fields.
    @Shadow
    protected boolean state;

    @Shadow
    protected LerpedFloat charge;

    // Registered event listeners.
    @Unique
    private final Set<Listener> cpgoc$listeners =
            Collections.newSetFromMap(new WeakHashMap<>());

    // Temporary charge value used during the native charging operation.
    @Unique
    private float cpgoc$previousCharge;

    // Checks whether this breaker exists on the logical server.
    @Unique
    private boolean cpgoc$isServer() {
        HvBreakerBlockEntity breaker =
                (HvBreakerBlockEntity) (Object) this;

        return breaker.getLevel() != null
                && !breaker.getLevel().isClientSide
                && !breaker.isRemoved();
    }

    // Listener registration.
    @Override
    public void cpgoc$addListener(Listener listener) {
        cpgoc$listeners.add(listener);
    }

    @Override
    public void cpgoc$removeListener(Listener listener) {
        cpgoc$listeners.remove(listener);
    }

    // Dispatches an electrical state change.
    @Override
    public void cpgoc$emitStateChanged(boolean closed) {
        if (!cpgoc$isServer()) {
            return;
        }

        for (Listener listener : cpgoc$listeners.toArray(new Listener[0])) {
            listener.onStateChanged(closed);
        }
    }

    // Dispatches mechanical charging completion.
    @Override
    public void cpgoc$emitCharged() {
        if (!cpgoc$isServer()) {
            return;
        }

        for (Listener listener : cpgoc$listeners.toArray(new Listener[0])) {
            listener.onCharged();
        }
    }

    // Dispatches an automatic overcurrent trip.
    @Override
    public void cpgoc$emitTrip() {
        if (!cpgoc$isServer()) {
            return;
        }

        for (Listener listener : cpgoc$listeners.toArray(new Listener[0])) {
            listener.onTrip();
        }
    }

    // Detects completed native redstone switching.
    @Inject(
        method = "trigger",
        at = @At(
            value = "INVOKE",
            target = "Lorg/patryk3211/powergrid/electricity/electricswitch/HvBreakerBlockEntity;notifyUpdate()V",
            shift = At.Shift.AFTER
        )
    )
    private void cpgoc$onNativeSwitch(CallbackInfo ci) {
        cpgoc$emitStateChanged(state);
    }

    // Captures charge immediately before native spring charging.
    @Inject(
        method = "tick",
        at = @At(
            value = "INVOKE",
            target = "Lnet/createmod/catnip/animation/LerpedFloat;tickChaser()V",
            shift = At.Shift.BEFORE
        )
    )
    private void cpgoc$beforeCharging(CallbackInfo ci) {
        cpgoc$previousCharge = charge.getValue();
    }

    // Detects the exact transition to a fully charged spring.
    @Inject(
        method = "tick",
        at = @At(
            value = "INVOKE",
            target = "Lnet/createmod/catnip/animation/LerpedFloat;tickChaser()V",
            shift = At.Shift.AFTER
        )
    )
    private void cpgoc$afterCharging(CallbackInfo ci) {
        if (!state
                && cpgoc$previousCharge < 1.0f
                && charge.getValue() == 1.0f) {

            cpgoc$emitCharged();
        }
    }

    // Detects completed native overcurrent protection.
    @Inject(
        method = "tick",
        at = @At(
            value = "INVOKE",
            target = "Lorg/patryk3211/powergrid/electricity/electricswitch/HvBreakerBlockEntity;notifyUpdate()V",
            shift = At.Shift.AFTER
        )
    )
    private void cpgoc$onNativeTrip(CallbackInfo ci) {
        cpgoc$emitTrip();
        cpgoc$emitStateChanged(false);
    }
}