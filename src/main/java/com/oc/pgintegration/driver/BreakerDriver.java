package com.oc.pgintegration.driver;

// OpenComputers API
import li.cil.oc.api.Network;
import li.cil.oc.api.driver.NamedBlock;
import li.cil.oc.api.machine.Arguments;
import li.cil.oc.api.machine.Callback;
import li.cil.oc.api.machine.Context;
import li.cil.oc.api.machine.Machine;
import li.cil.oc.api.network.Component;
import li.cil.oc.api.network.ManagedEnvironment;
import li.cil.oc.api.network.Node;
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

    @Override
    public Class<?> getBlockEntityClass() {
        return HvBreakerBlockEntity.class;
    }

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

        // Previous values used to detect transitions.
        private boolean previousClosed;
        private boolean previousCharged;

        public Environment(HvBreakerBlockEntity breaker) {
            this.breaker = breaker;
            this.accessor = (HvBreakerAccessor) breaker;

            this.previousClosed = accessor.cpgoc$getState();
            this.previousCharged =
                    accessor.cpgoc$getCharge().getValue() == 1.0f;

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

        @Override
        public boolean canUpdate() {
            return true;
        }

        // Resolves the publicly accessible component node.
        private Node getPublicNode() {
            if (node().network() == null) {
                return null;
            }

            // Find the compound component wrapping this environment.
            for (Node neighbor : node().neighbors()) {
                if (neighbor instanceof Component component
                        && component.name().equals("pg_breaker")) {
                    return neighbor;
                }
            }

            // Support environments connected without a wrapper.
            return node();
        }

        // Delivers signals using the public component address.
        private void sendSignal(String name, Object... args) {
            Node source = getPublicNode();

            if (source == null || source.network() == null) {
                return;
            }

            // Prepend the public component address.
            Object[] payload = new Object[args.length + 1];

            payload[0] = source.address();

            System.arraycopy(
                    args, 0,
                    payload, 1,
                    args.length
            );

            // Notify computers with access to this component.
            for (Node reachable : source.reachableNodes()) {
                if (reachable.host() instanceof Machine machine
                        && machine.components().containsKey(source.address())) {

                    machine.signal(name, payload);
                }
            }
        }

        // Detects breaker state and spring charge transitions.
        @Override
        public void update() {

            if (breaker.isRemoved()
                    || breaker.getLevel() == null
                    || breaker.getLevel().isClientSide) {
                return;
            }

            boolean closed = accessor.cpgoc$getState();
            boolean charged =
                    accessor.cpgoc$getCharge().getValue() == 1.0f;

            // Detect opening or closing.
            if (closed != previousClosed) {
                sendSignal("pg_breaker_state", closed);
            }

            // Detect completion of mechanical charging.
            if (charged && !previousCharged && !closed) {
                sendSignal("pg_breaker_charged");
            }

            previousClosed = closed;
            previousCharged = charged;
        }

        // Returns the electrical switching state.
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
        @Callback(doc = "function():number -- Returns the trip current in amperes. Zero disables tripping.")
        public Object[] getTripCurrent(Context context, Arguments args) {
            return new Object[]{
                accessor.cpgoc$getSetting().getValue()
            };
        }

        // Opens the breaker.
        @Callback(doc = "function():boolean -- Opens the breaker.")
        public Object[] open(Context context, Arguments args) {
            return new Object[]{
                ((BreakerControl) breaker).cpgoc$setClosed(false)
            };
        }

        // Closes the breaker if fully charged.
        @Callback(doc = "function():boolean -- Closes the breaker if fully charged.")
        public Object[] close(Context context, Arguments args) {
            return new Object[]{
                ((BreakerControl) breaker).cpgoc$setClosed(true)
            };
        }
    }
}