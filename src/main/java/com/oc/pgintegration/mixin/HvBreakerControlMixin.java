package com.oc.pgintegration.mixin;

// Mixin API
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

// Minecraft API
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

// Create API
import net.createmod.catnip.animation.LerpedFloat;

// Power Grid API
import org.patryk3211.powergrid.collections.ModdedSoundEvents;
import org.patryk3211.powergrid.electricity.electricswitch.HvBreakerBlockEntity;
import org.patryk3211.powergrid.electricity.sim.SwitchedWire;
import org.patryk3211.powergrid.kinetics.base.ElectricKineticBlockEntity;

// Integration API
import com.oc.pgintegration.api.BreakerControl;

@Mixin(value = HvBreakerBlockEntity.class, remap = false)
public abstract class HvBreakerControlMixin
        extends ElectricKineticBlockEntity
        implements BreakerControl {

    // References to existing Power Grid fields.
    @Shadow
    protected boolean state;

    @Shadow
    protected LerpedFloat charge;

    @Shadow
    private SwitchedWire wire;

    protected HvBreakerControlMixin(
            BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public boolean cpgoc$setClosed(boolean closed) {

        // Only allow switching on the server.
        if (level == null || level.isClientSide || isRemoved()) {
            return false;
        }

        // Already in the requested state.
        if (state == closed) {
            return true;
        }

        // Closing requires a fully charged spring.
        if (closed && charge.getValue() != 1.0f) {
            return false;
        }

        // Update the breaker state.
        state = closed;

        // Update the electrical simulation.
        if (wire != null) {
            wire.setState(state);
        } else {
            electricBehaviour.rebuildCircuit(false);
        }

        // Preserve native mechanical charge behavior.
        charge.setValueNoUpdate(state ? 1.0 : 0.0);

        // Play the appropriate native switching sound.
        if (state) {
            ModdedSoundEvents.BREAKER_ON.playOnServer(
                    level, worldPosition);
        } else {
            ModdedSoundEvents.BREAKER_OFF.playOnServer(
                    level, worldPosition);
        }

        // Synchronize the updated block entity.
        notifyUpdate();

        return true;
    }
}