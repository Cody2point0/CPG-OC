package com.oc.pgintegration.driver;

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

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import org.patryk3211.powergrid.electricity.electricswitch.HvBreakerBlockEntity;
import org.patryk3211.powergrid.electricity.sim.SwitchedWire;

import com.oc.pgintegration.mixin.HvBreakerAccessor;
import com.oc.pgintegration.api.BreakerControl;
import com.oc.pgintegration.api.BreakerEvents;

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
            implements NamedBlock, BreakerEvents.Listener {

        private final HvBreakerBlockEntity breaker;
        private final HvBreakerAccessor accessor;
        private final BreakerEvents events;

        public Environment(HvBreakerBlockEntity breaker) {
            this.breaker = breaker;
            this.accessor = (HvBreakerAccessor) breaker;
            this.events = (BreakerEvents) breaker;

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

        // Register the event listener when connected.
        @Override
        public void onConnect(Node node) {
            super.onConnect(node);

            if (node == node()) {
                events.cpgoc$addListener(this);
            }
        }

        // Remove the event listener when disconnected.
        @Override
        public void onDisconnect(Node node) {
            super.onDisconnect(node);

            if (node == node()) {
                events.cpgoc$removeListener(this);
            }
        }

        // Locate the publicly visible component node.
        private Node getPublicNode() {
            if (node().network() == null) {
                return null;
            }

            for (Node neighbor : node().neighbors()) {
                if (neighbor instanceof Component component
                        && component.name().equals("pg_breaker")) {
                    return neighbor;
                }
            }

            return node();
        }

        // Deliver events to computers with access to this component.
        private void sendSignal(String name, Object... args) {
            Node source = getPublicNode();

            if (source == null || source.network() == null) {
                return;
            }

            Object[] payload = new Object[args.length + 1];

            payload[0] = source.address();

            System.arraycopy(args, 0, payload, 1, args.length);

            for (Node reachable : source.reachableNodes()) {
                if (reachable.host() instanceof Machine machine
                        && machine.components().containsKey(source.address())) {
                    machine.signal(name, payload);
                }
            }
        }

        @Override
        public void onStateChanged(boolean closed) {
            sendSignal("pg_breaker_state", closed);
        }

        @Override
        public void onCharged() {
            sendSignal("pg_breaker_charged");
        }

        @Override
        public void onTrip() {
            sendSignal("pg_breaker_trip");
        }

        // Read the breaker contact state.
        @Callback(doc = "function():boolean -- Returns whether the breaker is closed.")
        public Object[] isClosed(Context context, Arguments args) {
            return new Object[]{accessor.cpgoc$getState()};
        }

        // Determine whether the closing spring is fully charged.
        @Callback(doc = "function():boolean -- Returns whether the spring is fully charged.")
        public Object[] isCharged(Context context, Arguments args) {
            return new Object[]{
                accessor.cpgoc$getCharge().getValue() == 1.0f
            };
        }

        // Read the spring charge as a fraction.
        @Callback(doc = "function():number -- Returns the spring charge from 0 to 1.")
        public Object[] getCharge(Context context, Arguments args) {
            return new Object[]{accessor.cpgoc$getCharge().getValue()};
        }

        // Read the configured overcurrent protection threshold.
        @Callback(doc = "function():number -- Returns the trip current in amperes. Zero disables tripping.")
        public Object[] getTripCurrent(Context context, Arguments args) {
            return new Object[]{accessor.cpgoc$getSetting().getValue()};
        }

        // Configure the native overcurrent protection threshold.
        @Callback(doc = "function(amps:number):number -- Sets the trip current from 0 to 100 A and returns the applied setting. Zero disables tripping.")
        public Object[] setTripCurrent(Context context, Arguments args) {
            double requested = args.checkDouble(0);

            // Reject invalid or fractional settings.
            if (!Double.isFinite(requested)
                    || requested < 0
                    || requested > 100
                    || requested != Math.floor(requested)) {

                return new Object[]{
                    null, "Trip current must be an integer from 0 to 100 A"
                };
            }

            // Use Create's native setter for persistence and synchronization.
            accessor.cpgoc$getSetting().setValue((int) requested);

            return new Object[]{accessor.cpgoc$getSetting().getValue()};
        }

        // Read the absolute current through the breaker.
        @Callback(doc = "function():number -- Returns current through the breaker in amperes.")
        public Object[] getCurrent(Context context, Arguments args) {

            if (!accessor.cpgoc$getState()) {
                return new Object[]{0.0};
            }

            SwitchedWire wire = accessor.cpgoc$getWire();

            if (wire == null || !wire.isConverged()) {
                return new Object[]{
                    null, "Electrical simulation unavailable"
                };
            }

            return new Object[]{Math.abs(wire.current())};
        }

        // Open the breaker regardless of spring charge.
        @Callback(doc = "function():boolean -- Opens the breaker.")
        public Object[] open(Context context, Arguments args) {
            return new Object[]{
                ((BreakerControl) breaker).cpgoc$setClosed(false)
            };
        }

        // Close the breaker only when fully charged.
        @Callback(doc = "function():boolean -- Closes the breaker if fully charged.")
        public Object[] close(Context context, Arguments args) {
            return new Object[]{
                ((BreakerControl) breaker).cpgoc$setClosed(true)
            };
        }
    }
}