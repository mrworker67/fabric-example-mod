package com.donutsmp;

import net.fabricmc.api.ModInitializer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Donutsmp Client - a small, donut flavoured client-side mod.
 *
 * <p>The server-side (common) entry point only hosts shared metadata.
 * All actual functionality lives in the client entry point.</p>
 */
public class Donutsmp implements ModInitializer {
	public static final String MOD_ID = "donutsmp";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Donutsmp Client is on the menu!");
	}
}
