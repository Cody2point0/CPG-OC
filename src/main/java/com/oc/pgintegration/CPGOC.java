package com.oc.pgintegration;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;

// four billion imports for all the shiiii
import li.cil.oc.api.Driver;
import com.oc.pgintegration.driver.AmmeterDriver;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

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
            Driver.add(new AmmeterDriver());
            LOGGER.info("Registered Power Grid ammeter driver.");
        });
    }
}
