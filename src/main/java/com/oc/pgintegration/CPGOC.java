package com.oc.pgintegration;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;

// driver adders i think
import li.cil.oc.api.Driver;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent; // fuck my life i have no idea

// the actual driver adders
import com.oc.pgintegration.driver.AmmeterDriver;
import com.oc.pgintegration.driver.VoltmeterDriver;
import com.oc.pgintegration.driver.WattmeterDriver;
import com.oc.pgintegration.driver.ThermometerDriver;
import com.oc.pgintegration.driver.BreakerDriver;
import com.oc.pgintegration.driver.EnergyMeterDriver;
import com.oc.pgintegration.driver.BatteryDriver;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(CPGOC.MODID)
public class CPGOC {
    // Define mod id in a common place for everything to reference
    public static final String MODID = "cpg_oc";
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();

    // The constructor for the mod class is the first code that is run when your mod is loaded.
    // FML will recognize some parameter types like IEventBus or ModContainer and pass them in automatically.
    public CPGOC(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
    }

    /**
     * Registers OpenComputers integration drivers during common setup.
     */
    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            // gauges
            Driver.add(new AmmeterDriver());
            LOGGER.info("Registered Power Grid ammeter driver.");
            Driver.add(new VoltmeterDriver());
            LOGGER.info("Registered Power Grid voltmeter driver.");
            Driver.add(new WattmeterDriver());
            LOGGER.info("Registered Power Grid wattmeter driver.");
            Driver.add(new ThermometerDriver());                                // that other one
            LOGGER.info("Registered Power Grid thermometer driver.");

            // actual shit!
            Driver.add(new BreakerDriver());
            LOGGER.info("Registered Power Grid breaker driver.");
            Driver.add(new EnergyMeterDriver());
            LOGGER.info("Registered Power Grid energy meter driver.");

            // BATTERIESSSSSSSSS
            Driver.add(new BatteryDriver());
            LOGGER.info("Registered Power Grid battery driver.");

            if (ModList.get().isLoaded("powergrid_batteries")) {
                LOGGER.info("More PG Batteries detected. Extended battery support enabled.");
            } else {
                LOGGER.info("More PG Batteries not installed. Using native battery support.");
            }
        });
    }
}
