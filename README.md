# Create: Power Grid — OpenComputers: Rebooted Integration

An integration mod connecting Create: Power Grid with OpenComputers: Rebooted, allowing programmable electrical monitoring, breaker control, battery management, and SCADA systems.

## Requirements

- Minecraft 1.21.1
- NeoForge
- Create 6.0.10
- Create: Power Grid 0.6.2
- OpenComputers: Rebooted 1.9.5
- Architectury API

### Optional Dependencies

- Create: Power Grid Batteries 1.0.1

Extended battery support is automatically available when the battery addon is installed.

## Installation

Place the mod JAR in your Minecraft `mods` directory alongside the required dependencies.

## Getting Started

Place an OpenComputers adapter adjacent to a supported Power Grid block and connect the adapter to your computer network.

Use the `components` command to discover connected devices.

## Supported Components

| Component | Name |
|---|---|
| Ammeter | `pg_ammeter` |
| Voltmeter | `pg_voltmeter` |
| Wattmeter | `pg_wattmeter` |
| Thermometer | `pg_thermometer` |
| High-voltage breaker | `pg_breaker` |
| Energy meter | `pg_energy_meter` |
| Battery | `pg_battery` |

## Component API

### Ammeter

`pg_ammeter`

| Method | Description |
|---|---|
| `getCurrent()` | Returns signed current in amperes. |

### Voltmeter

`pg_voltmeter`

| Method | Description |
|---|---|
| `getVoltage()` | Returns voltage in volts. |

### Wattmeter

`pg_wattmeter`

| Method | Description |
|---|---|
| `getPower()` | Returns power in watts. |

### Thermometer

`pg_thermometer`

| Method | Description |
|---|---|
| `getTemperature()` | Returns current temperature in °C. |
| `getMaxTemperature()` | Returns maximum recorded temperature in °C. |
| `resetMaxTemperature()` | Resets the maximum temperature to the current reading. |

Temperature readings are not limited by the physical gauge's display range.

### High-Voltage Breaker

`pg_breaker`

| Method | Description |
|---|---|
| `open()` | Opens the breaker. Returns success as a boolean. |
| `close()` | Closes the breaker if mechanically charged. Returns success as a boolean. |
| `isClosed()` | Returns whether the breaker is closed. |
| `isCharged()` | Returns whether the breaker is fully charged. |
| `getCharge()` | Returns mechanical charge from 0 to 1. |
| `getCurrent()` | Returns absolute current in amperes. |
| `getTripCurrent()` | Returns the configured trip threshold in amperes. |
| `setTripCurrent(amps)` | Sets the trip threshold and returns the applied value. |

The trip threshold must be an integer between 0 and 100 A.
Setting the threshold to zero disables automatic tripping.

Remote operation preserves native breaker mechanics.
Closing requires mechanical charge, while opening does not.
Automatic overcurrent protection remains functional independently
of the computer.

#### Breaker Events

| Event | Arguments |
|---|---|
| `pg_breaker_state` | address, closed |
| `pg_breaker_charged` | address |
| `pg_breaker_trip` | address |

Events are emitted when the breaker changes state, becomes fully
charged while open, or automatically trips.

### Energy Meter

`pg_energy_meter`

| Method | Description |
|---|---|
| `getEnergy()` | Returns accumulated energy in the configured unit. |
| `getUnit()` | Returns `"Wh"` or `"kWh"`. |
| `resetEnergy()` | Resets the accumulated energy counter. |

The energy meter preserves Power Grid's native counter behaviour.

### Battery

`pg_battery`

| Method | Description |
|---|---|
| `getCapacity()` | Returns total assembly capacity in joules. |
| `getStoredEnergy()` | Returns stored energy in joules. |
| `getChargePercent()` | Returns charge percentage from 0 to 100. |
| `getPower()` | Returns electrical power in watts. |
| `getSize()` | Returns the number of blocks in the assembly. |
| `getType()` | Returns the battery tier. |
| `getTemperature()` | Returns assembly temperature in °C. |

Positive power indicates discharging.
Negative power indicates charging.

Battery assemblies are resolved dynamically, allowing batteries
to merge and split without requiring computer reconfiguration.

Multiple adapters connected to the same assembly may report
the same assembly totals.

#### Supported Battery Tiers

| Type | Capacity per block | Capacity (Wh) |
|---|---:|---:|
| `basic` | 432 kJ | 120 |
| `small` | 3.6 MJ | 1,000 |
| `medium` | 18 MJ | 5,000 |
| `highVoltage` | 90 MJ | 25,000 |
| `substation` | 450 MJ | 125,000 |

The basic battery is provided by Power Grid.
Additional tiers require Create: Power Grid Batteries.

Unrecognized battery capacities return `"unknown"`.

Battery temperature monitoring requires Power Grid's overheating
configuration to be enabled. Changes to this configuration require
a world reload.

Unavailable measurements may return `nil` followed by an error message.

## Lua Examples

### Read Current

```lua
local component = require("component")
local ammeter = component.pg_ammeter

print(ammeter.getCurrent(), "A")
```

### Monitor Batteries

```lua
local component = require("component")

for address in component.list("pg_battery") do
    local battery = component.proxy(address)

    print("Address:", address)
    print("Type:", battery.getType())
    print("Charge:", battery.getChargePercent(), "%")
    print("Power:", battery.getPower(), "W")
    print("Temperature:", battery.getTemperature())
end
```

### Monitor Breaker Trips

```lua
local event = require("event")

while true do
    local _, address = event.pull("pg_breaker_trip")
    print("Breaker tripped:", address)
end
```

## Design Philosophy

This mod exposes existing Power Grid instrumentation and equipment
through OpenComputers. It does not introduce additional electrical
simulation mechanics or bypass native equipment limitations.

## Development Status

Version 0.1.0 — Initial release candidate.

All seven component drivers have been tested in the development
environment, including optional battery addon compatibility.