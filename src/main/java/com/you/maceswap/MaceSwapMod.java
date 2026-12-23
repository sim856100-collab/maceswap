package com.you.maceswap;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MaceSwapMod implements ClientModInitializer {
    public static final String MOD_ID = "maceswap";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        LOGGER.info("[MaceSwap] loaded — jump-attack mace swap active");
    }
}
