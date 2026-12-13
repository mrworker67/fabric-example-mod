package dev.krypton.module.impl;

import dev.krypton.module.Module;

import java.util.ArrayList;
import java.util.List;

/**
 * Instantiates every module, in the order of data/modules.json in Krypton 5.9
 * (92 modules). Add new modules here.
 */
public final class ModuleRegistry {
	private ModuleRegistry() {
	}

	public static List<Module> createAll() {
		List<Module> modules = new ArrayList<>();
		modules.add(new AdminList());
		modules.add(new AimAssist());
		modules.add(new AnchorMacro());
		modules.add(new AnchorOptimizer());
		modules.add(new AntiTrap());
		modules.add(new AntiVanishAlert());
		modules.add(new AspectRatio());
		modules.add(new AutoClicker());
		modules.add(new AutoCrystal());
		modules.add(new AutoDoubleHand());
		modules.add(new AutoEat());
		modules.add(new AutoFirework());
		modules.add(new AutoHitCrystal());
		modules.add(new AutoInvTotem());
		modules.add(new AutoJumpReset());
		modules.add(new AutoLog());
		modules.add(new AutoLoot());
		modules.add(new AutoMine());
		modules.add(new AutoPot());
		modules.add(new AutoReconnect());
		modules.add(new AutoRespawn());
		modules.add(new AutoSell());
		modules.add(new AutoSpawnerSell());
		modules.add(new AutoTool());
		modules.add(new AutoTotem());
		modules.add(new AutoTpa());
		modules.add(new AutoWalk());
		modules.add(new BlockESP());
		modules.add(new BlockNotifier());
		modules.add(new BlockOutline());
		modules.add(new ChatMacro());
		modules.add(new ClickGUI());
		modules.add(new CordSnapper());
		modules.add(new Crosshair());
		modules.add(new CrystalOptimizer());
		modules.add(new DiscordPresence());
		modules.add(new DoubleAnchor());
		modules.add(new ElytraGlide());
		modules.add(new ElytraSwap());
		modules.add(new FakePay());
		modules.add(new FakePlayer());
		modules.add(new FakeStats());
		modules.add(new FastPlace());
		modules.add(new FPSBoost());
		modules.add(new Freecam());
		modules.add(new FreeLook());
		modules.add(new Fullbright());
		modules.add(new Goon());
		modules.add(new HitBox());
		modules.add(new HoleESP());
		modules.add(new HoverTotem());
		modules.add(new HUD());
		modules.add(new InventoryHUD());
		modules.add(new ItemDropper());
		modules.add(new JumpCircles());
		modules.add(new KeyPearl());
		modules.add(new KeyWindCharge());
		modules.add(new LightFinder());
		modules.add(new MaceBomber());
		modules.add(new MaceSwap());
		modules.add(new MobESP());
		modules.add(new MusicHUD());
		modules.add(new NameProtect());
		modules.add(new NameTags());
		modules.add(new NetheriteFinder());
		modules.add(new NoHitDelay());
		modules.add(new OreSim());
		modules.add(new PearlTrajectory());
		modules.add(new PlayerCosmetics());
		modules.add(new PlayerESP());
		modules.add(new PotionRefill());
		modules.add(new Proxy());
		modules.add(new Radio());
		modules.add(new RealHitBox());
		modules.add(new SeedChunkFinder());
		modules.add(new ShieldBreaker());
		modules.add(new SkinProtect());
		modules.add(new SpawnerBeam());
		modules.add(new SpawnerProtect());
		modules.add(new SpearSwap());
		modules.add(new Sprint());
		modules.add(new StaticHitBoxes());
		modules.add(new StorageESP());
		modules.add(new SusChunkFinder());
		modules.add(new SusChunkV2());
		modules.add(new SuspiciousESP());
		modules.add(new SwingSpeed());
		modules.add(new TargetHUD());
		modules.add(new TotemOffhand());
		modules.add(new TriggerBot());
		modules.add(new TunnelBaseFinder());
		modules.add(new WeatherNotifier());
		return modules;
	}
}
