package com.oc.pgintegration.driver;

// OpenComputers API
import li.cil.oc.api.Network;
import li.cil.oc.api.driver.NamedBlock;
import li.cil.oc.api.machine.Arguments;
import li.cil.oc.api.machine.Callback;
import li.cil.oc.api.machine.Context;
import li.cil.oc.api.network.ManagedEnvironment;
import li.cil.oc.api.network.Visibility;
import li.cil.oc.api.prefab.AbstractManagedEnvironment;
import li.cil.oc.api.prefab.DriverSidedBlockEntity;

// Minecraft API
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

// Power Grid API
import org.patryk3211.powergrid.electricity.electricswitch.HvBreakerBlockEntity;

// Integration Mixins
import com.oc.pgintegration.mixin.HvBreakerAccessor;

// ze apiii
import com.oc.pgintegration.api.BreakerControl;

public class BreakerDriver extends DriverSidedBlockEntity {

    // Identifies the supported block entity.
    @Override
    public Class<?> getBlockEntityClass() {
        return HvBreakerBlockEntity.class;
    }

    // Creates an OC environment for an adjacent breaker.
    @Override
    public ManagedEnvironment createEnvironment(
            Level level, BlockPos pos, Direction side) {

        if (level.getBlockEntity(pos) instanceof HvBreakerBlockEntity breaker) {
            return new Environment(breaker);
        }

        return null;
    }

    public static class Environment extends AbstractManagedEnvironment
            implements NamedBlock {

        private final HvBreakerBlockEntity breaker;
        private final HvBreakerAccessor accessor;

        // Initializes the component and its Mixin accessor.
        public Environment(HvBreakerBlockEntity breaker) {
            this.breaker = breaker;
            this.accessor = (HvBreakerAccessor) breaker;

            setNode(Network.newNode(this, Visibility.Network)
                    .withComponent("pg_breaker")
                    .create());
        }

        @Override
        public String preferredName() {
            return "pg_breaker";
        }

        @Override
        public int priority() {
            return 10;
        }

        // Returns the current electrical switching state.
        @Callback(doc = "function():boolean -- Returns whether the breaker is closed.")
        public Object[] isClosed(Context context, Arguments args) {
            return new Object[]{accessor.cpgoc$getState()};
        }

        // Returns whether the mechanical spring is fully charged.
        @Callback(doc = "function():boolean -- Returns whether the spring is fully charged.")
        public Object[] isCharged(Context context, Arguments args) {
            return new Object[]{
                accessor.cpgoc$getCharge().getValue() == 1.0f
            };
        }

        // Returns the mechanical spring charge from 0 to 1.
        @Callback(doc = "function():number -- Returns the spring charge from 0 to 1.")
        public Object[] getCharge(Context context, Arguments args) {
            return new Object[]{
                accessor.cpgoc$getCharge().getValue()
            };
        }

        // Returns the configured overcurrent trip threshold.
        // A value of zero disables automatic overcurrent tripping.
        @Callback(doc = "function():number -- Returns the trip current in amperes. Zero disables tripping.")
        public Object[] getTripCurrent(Context context, Arguments args) {
            return new Object[]{
                accessor.cpgoc$getSetting().getValue()
            };
        }

        // Opens the breaker regardless of spring charge.
        @Callback(doc = "function():boolean -- Opens the breaker.")
        public Object[] open(Context context, Arguments args) {
            return new Object[]{
                ((BreakerControl) breaker).cpgoc$setClosed(false)
            };
        }

        // Closes the breaker only when fully charged.
        @Callback(doc = "function():boolean -- Closes the breaker if fully charged.")
        public Object[] close(Context context, Arguments args) {
            return new Object[]{
                ((BreakerControl) breaker).cpgoc$setClosed(true)
            };
        }
    }
}