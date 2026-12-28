package grcmcs.minecraft.mods.pomkotsmechs;

import grcmcs.minecraft.mods.pomkotsmechs.platform.NetworkManager;
import grcmcs.minecraft.mods.pomkotsmechs.platform.Platform;
import grcmcs.minecraft.mods.pomkotsmechs.client.gui.*;
import grcmcs.minecraft.mods.pomkotsmechs.client.gui.arena.*;
import grcmcs.minecraft.mods.pomkotsmechs.client.gui.datapad.DataPadKeyCardScreen;
import grcmcs.minecraft.mods.pomkotsmechs.client.gui.datapad.DataPadScreen;
import grcmcs.minecraft.mods.pomkotsmechs.client.gui.narration.IntroNarrationScreen;
import grcmcs.minecraft.mods.pomkotsmechs.client.gui.pilot.PilotScreen;
import grcmcs.minecraft.mods.pomkotsmechs.client.hud.HudPipelines;
import grcmcs.minecraft.mods.pomkotsmechs.client.hud.PomkotsHud;
import grcmcs.minecraft.mods.pomkotsmechs.client.hud.RadioCommunicationHud;
import grcmcs.minecraft.mods.pomkotsmechs.client.hud.RadioPlayerPortraitRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.client.hud.RadioCommunicationManager;
import grcmcs.minecraft.mods.pomkotsmechs.client.hud.MissionHudManager;
import grcmcs.minecraft.mods.pomkotsmechs.client.hud.MissionObjectiveHud;
import grcmcs.minecraft.mods.pomkotsmechs.client.hud.MissionPresentationHud;
import grcmcs.minecraft.mods.pomkotsmechs.client.hud.MissionTargetMarkerHud;
import grcmcs.minecraft.mods.pomkotsmechs.client.hud.MissionTargetMarkerManager;
import grcmcs.minecraft.mods.pomkotsmechs.client.hud.MissionAlertOverlay;
import grcmcs.minecraft.mods.pomkotsmechs.client.input.MechCameraHandler;
import grcmcs.minecraft.mods.pomkotsmechs.client.input.UserInteractionManager;
import grcmcs.minecraft.mods.pomkotsmechs.client.misc.ClientHudShake;
import grcmcs.minecraft.mods.pomkotsmechs.client.misc.ClientScreenShake;
import grcmcs.minecraft.mods.pomkotsmechs.client.misc.ClientElevatorRider;
import grcmcs.minecraft.mods.pomkotsmechs.client.misc.FlightClientController;
import grcmcs.minecraft.mods.pomkotsmechs.client.misc.PomkotsItemTintSources;
import grcmcs.minecraft.mods.pomkotsmechs.client.particles.*;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.*;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.misc.BlockPlacementPreviewRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.misc.PlacementPreviewRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.misc.MissionMarkerRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.projectile.*;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.radar.RadarArrowRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.scan.ScanBlockEntityHighlightRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.scan.ScanPulseEntityRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.turret.Pmt01EntityRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.turret.Pmt02EntityRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.turret.Pmt03EntityRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.turret.Pmt04EntityRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.client.sound.PomkotsSoundManager;
import grcmcs.minecraft.mods.pomkotsmechs.client.sound.PomkotsBGMManager;
import grcmcs.minecraft.mods.pomkotsmechs.config.datapack.PomkotsDataPackManager;
import grcmcs.minecraft.mods.pomkotsmechs.items.circuits.CircuitItemProperties;
import grcmcs.minecraft.mods.pomkotsmechs.misc.scan.ClientScanManager;
import grcmcs.minecraft.mods.pomkotsmechs.radio.RadioInterruptMode;
import grcmcs.minecraft.mods.pomkotsmechs.radio.RadioMessage;
import grcmcs.minecraft.mods.pomkotsmechs.sounds.bgm.BGMState;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.PomkotsVehicle;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import java.io.ByteArrayInputStream;
import java.util.List;

public class PomkotsMechsClient {
	private static final UserInteractionManager keyPressManager = new UserInteractionManager();

	public static void initialize() {
		EntityRenderers.register(PomkotsMechs.PMV01.get(), (context)->{
			return new Pmv01EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMV01B.get(), (context)->{
			return new Pmv01bEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMV02.get(), (context)->{
			return new Pmv02EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMV03P.get(), (context)->{
			return new Pmv03pEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMV03.get(), (context)->{
			return new Pmv03EntityRenderer(context);
		});

		EntityRenderers.register(PomkotsMechs.PMVC01.get(), (context)->{
			return new Pmvc01EntityRenderer(context);
		});

		EntityRenderers.register(PomkotsMechs.PMVT01.get(), (context)->{
			return new Pmvt01EntityRenderer(context);
		});

		EntityRenderers.register(PomkotsMechs.PMB01.get(), (context)->{
			return new Pmb01EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMB01MK2.get(), (context)->{
			return new Pmb01mk2EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMB02.get(), (context)->{
			return new Pmb02EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMB03.get(), (context)->{
			return new Pmb03EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMB04.get(), (context)->{
			return new Pmb04EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMB05.get(), (context)->{
			return new Pmb05EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMB06.get(), (context)->{
			return new Pmb06EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMB07.get(), (context)->{
			return new Pmb07EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMB08.get(), (context)->{
			return new Pmb08EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMB09.get(), (context)->{
			return new HumanoidBossRenderer<>(context, "pmb09");
		});
		EntityRenderers.register(PomkotsMechs.PMB10.get(), (context)->{
			return new HumanoidBossRenderer<>(context, "pmb10");
		});
		EntityRenderers.register(PomkotsMechs.PMB11.get(), (context)->{
			return new HumanoidBossRenderer<>(context, "pmb11");
		});
		EntityRenderers.register(PomkotsMechs.PMB12.get(), (context)->{
			return new HumanoidBossRenderer<>(context, "pmb12");
		});
		EntityRenderers.register(PomkotsMechs.PMB12MK2.get(), (context)->{
			return new HumanoidBossRenderer<>(context, "pmb12mk2");
		});
		EntityRenderers.register(PomkotsMechs.PMB13.get(), (context)->{
			return new HumanoidBossRenderer<>(context, "pmb13");
		});


		EntityRenderers.register(PomkotsMechs.PMB99.get(), (context)->{
			return new Pmb99EntityRenderer(context);
		});

		EntityRenderers.register(PomkotsMechs.PMSS01.get(), (context)->{
			return new Pmss01EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMSS02.get(), (context)->{
			return new Pmss02EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMSS03.get(), (context)->{
			return new Pmss03EntityRenderer(context);
		});

		EntityRenderers.register(PomkotsMechs.PMS01.get(), (context)->{
			return new Pms01EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMS02.get(), (context)->{
			return new Pms02EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMS03.get(), (context)->{
			return new Pms03EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMS04.get(), (context)->{
			return new Pms04EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMS05.get(), (context)->{
			return new Pms05EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMS06.get(), (context)->{
			return new Pms06EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMS07.get(), (context)->{
			return new Pms07EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMS08.get(), (context)->{
			return new Pms08EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMS09.get(), (context)->{
			return new Pms09EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMS10.get(), (context)->{
			return new Pms10EntityRenderer(context);
		});

		EntityRenderers.register(PomkotsMechs.PMC01.get(), (context)->{
			return new Pmc01EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMC02.get(), (context)->{
			return new Pmc02EntityRenderer(context);
		});

		EntityRenderers.register(PomkotsMechs.PMT01.get(), (context)->{
			return new Pmt01EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMT02.get(), (context)->{
			return new Pmt02EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMT03.get(), (context)->{
			return new Pmt03EntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PMT04.get(), (context)->{
			return new Pmt04EntityRenderer(context);
		});

		EntityRenderers.register(PomkotsMechs.MECH_TRADER.get(), (context)->{
			return new MechTraderEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.MECH_PILOT.get(), (context)->{
			return new MechPilotEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.KARAN.get(), KaranEntityRenderer::new);
		EntityRenderers.register(PomkotsMechs.ARENA_RECEP.get(), (context)->{
			return new ArenaReceptionistEntityRenderer(context);
		});

		EntityRenderers.register(PomkotsMechs.EARTHBREAK2.get(), (context)->{
			return new EarthbreakEntityRenderer(context);
		});

		EntityRenderers.register(PomkotsMechs.PLAYERDUMMY.get(), (context)->{
			return new PlayerDummyEntityRenderer(context);
		});


		EntityRenderers.register(PomkotsMechs.BULLET.get(), (context)->{
			return new BulletEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.BULLETMIDDLE.get(), (context)->{
			return new BulletMiddleEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.GRENADE.get(), (context)->{
			return new GrenadeEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.GRENADELARGE.get(), (context)->{
			return new GrenadeLargeEntityRenderer(context);
		});

		EntityRenderers.register(PomkotsMechs.MISSILE_GENERIC.get(), (context)->{
			return new MissileGenericEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.MISSILE_GENERIC_LARGE.get(), (context)->{
			return new MissileGenericEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.MISSILE_SPLITTING.get(), (context)->{
			return new MissileGenericEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.MISSILE_VERTICAL.get(), (context)->{
			return new MissileBaseEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.MISSILE_HORIZONTAL.get(), (context)->{
			return new MissileBaseEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.MISSILE_ENEMY.get(), (context)->{
			return new MissileBaseEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.MISSILE_ENEMY_LARGE.get(), (context)->{
			return new MissileBaseEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.MISSILE_POD.get(), (context)->{
			return new MissilePodEntityRenderer(context);
		});

		EntityRenderers.register(PomkotsMechs.BLOCK_PROJECTILE.get(), (context)->{
			return new BlockProjectileEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.BLOCK_MASS.get(), (context)->{
			return new BlockMassEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PRESENT_BOX.get(), (context)->{
			return new PresentBoxEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.BULLET_RIFLE.get(), (context)->{
			return new BulletRifleEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.BULLET_MACHINE.get(), (context)->{
			// Rifle renderer uses 1.2F: display this at 65% of the rifle size.
			return new BulletMachineEntityRenderer(context, 1.2F * 0.32F);
		});
		EntityRenderers.register(PomkotsMechs.BULLET_MACHINE_LARGE.get(), (context)->{
			// Gatling round: display at 80% of the rifle size.
			return new BulletMachineEntityRenderer(context, 1.2F * 0.38F);
		});
		EntityRenderers.register(PomkotsMechs.BULLET_GRENADE.get(), (context)->{
			return new BulletGrenadeEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.BULLET_GRENADE_LARGE.get(), (context)->{
			return new BulletGrenadeLargeEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.BULLET_BEAM.get(), (context)->{
			return new BulletBeamEntityRenderer(context);
		});

		EntityRenderers.register(PomkotsMechs.ROCK_SMALL.get(), (context)->{
			return new RockSmallEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.ROCK_LARGE.get(), (context)->{
			return new RockLargeEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.NEEDLE.get(), (context)->{
			return new NeedleEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.GIANT_TOMAHAWK.get(), GiantTomahawkRenderer::new);
		EntityRenderers.register(PomkotsMechs.SMALL_MOB_HITBOX.get(), SmallMobHitBoxRenderer::new);
		EntityRenderers.register(PomkotsMechs.MINE.get(), (context)->{
			return new MineEntityRenderer(context);
		});

		EntityRenderers.register(PomkotsMechs.EXPLOSION.get(), (context)->{
			return new ExplosionEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.EARTHBREAK.get(), (context)->{
			return new EarthbreakEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.EARTHRAISE.get(), (context)->{
			return new EarthraiseEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.EXPLOADSLASH.get(), (context)->{
			return new SlashEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.ARENA_CAMERA.get(), (context)->{
			return new ArenaCameraRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.CUTSCENE_CAMERA.get(), grcmcs.minecraft.mods.pomkotsmechs.client.renderer.CutsceneCameraRenderer::new);

		EntityRenderers.register(PomkotsMechs.WAVE_HOR.get(), (context)->{
			return new WaveHorizontalEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.KUJIRA.get(), (context)->{
			return new KujiraEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.PLATE.get(), (context)->{
			return new PlateEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.ALERT.get(), (context)->{
			return new AlertEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.ALERTRED.get(), (context)->{
			return new AlertEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.ELEVATOR.get(), (context)->{
			return new ElevatorEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.GENERIC_ELEVATOR.get(), GenericElevatorEntityRenderer::new);
		EntityRenderers.register(PomkotsMechs.ELEVATOR_LARGE.get(), LargeElevatorEntityRenderer::new);
		EntityRenderers.register(PomkotsMechs.ELEVATOR_MIDDLE.get(), grcmcs.minecraft.mods.pomkotsmechs.client.renderer.MiddleElevatorEntityRenderer::new);
		EntityRenderers.register(PomkotsMechs.GATE_HORIZONTAL.get(), HorizontalGateEntityRenderer::new);
		EntityRenderers.register(PomkotsMechs.REUSABLE_LASER.get(), ReusableLaserEntityRenderer::new);
		grcmcs.minecraft.mods.pomkotsmechs.entity.misc.GenericElevatorEntity
				.setClientTickHandler(ClientElevatorRider::onElevatorTick);

		EntityRenderers.register(PomkotsMechs.BOSSBOX.get(), (context)->{
			return new BossBoxEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.HITBOX1.get(), (context)->{
			return new HitBoxEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.HITBOX2.get(), (context)->{
			return new HitBoxEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.HITBOX_PMB02.get(), (context)->{
			return new BossHitBoxEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.HITBOX_PMB03.get(), (context)->{
			return new BossHitBoxEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.HITBOX_PMB06.get(), (context)->{
			return new BossHitBoxEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.HITBOX_PMB08.get(), (context)->{
			return new BossHitBoxEntityRenderer(context);
		});

		EntityRenderers.register(PomkotsMechs.RAID_CONTROLLER.get(), (context)->{
			return new RaidControllerEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.RAID_OBJECTIVE.get(), (context)->{
			return new RaidObjectiveEntityRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.DEFENSE_SHELTER.get(), DefenseShelterEntityRenderer::new);
		EntityRenderers.register(PomkotsMechs.TRANSPORT_SHIP.get(), TransportShipEntityRenderer::new);

		EntityRenderers.register(PomkotsMechs.PLACEMENT_PREVIEW.get(), (context)->{
			return new PlacementPreviewRenderer(context);
		});
		EntityRenderers.register(PomkotsMechs.MISSION_MARKER.get(), MissionMarkerRenderer::new);

		EntityRenderers.register(PomkotsMechs.BLOCK_PLACEMENT_PREVIEW.get(), (context)->{
			return new BlockPlacementPreviewRenderer(context);
		});

		EntityRenderers.register(
				PomkotsMechs.SCAN_PULSE.get(),
				ScanPulseEntityRenderer::new
		);

		EntityRenderers.register(
				PomkotsMechs.MECH_CAPSULE_PROJECTILE.get(),
				ThrownItemRenderer::new
		);

		if (Platform.isFabric()) {
			BlockEntityRenderers.register(PomkotsMechs.POMKOTS_CUBE_BLOCK_ENTITY.get(), (context)->{
				return new PomkotsCubeRenderer(context);
			});
			BlockEntityRenderers.register(PomkotsMechs.POMKOTS_CUBE_BLOCK_ENTITY_YELLOW.get(), (context)->{
				return new PomkotsCubeYellowRenderer(context);
			});
			BlockEntityRenderers.register(PomkotsMechs.POMKOTS_CUBE_BLOCK_ENTITY_RED.get(), (context)->{
				return new PomkotsCubeRedRenderer(context);
			});
			BlockEntityRenderers.register(PomkotsMechs.POMKOTS_CUBE_BLOCK_ENTITY_PURPLE.get(), (context)->{
				return new PomkotsCubePurpleRenderer(context);
			});
			BlockEntityRenderers.register(PomkotsMechs.PERSONAL_POMKOTS_CUBE_BLOCK_ENTITY.get(), PersonalPomkotsCubeRenderer::new);


			BlockEntityRenderers.register(PomkotsMechs.POMKOTS_LEVER_BLOCK_ENTITY.get(), (context)->{
				return new PomkotsLeverRenderer(context);
			});

			MenuScreens.register(PomkotsMechs.MECH_WORKBENCH_GUI.get(), MechWorkbenchScreen::new);
			MenuScreens.register(PomkotsMechs.PARTS_WORKBENCH_GUI.get(), PartsWorkbenchScreen::new);
			MenuScreens.register(PomkotsMechs.MECH_SALVAGER_GUI.get(), MechSalvagerScreen::new);
			MenuScreens.register(PomkotsMechs.POMKOTS_RADAR_GUI.get(), RadarTargetSelectScreen::new);
			MenuScreens.register(PomkotsMechs.MECH_TRADER_GUI.get(), MechTraderScreen::new);
			MenuScreens.register(PomkotsMechs.PILOT_CONFIG_GUI.get(), PilotScreen::new);
			MenuScreens.register(PomkotsMechs.ARENA_RECEPTIONIST.get(), ArenaReceptionistScreen::new);
			MenuScreens.register(PomkotsMechs.ARENA_RESULT_MENU.get(), ArenaBattleResultScreen::new);
			MenuScreens.register(PomkotsMechs.POMKOTS_DATAPAD_GUI.get(), DataPadScreen::new);
			MenuScreens.register(PomkotsMechs.POMKOTS_DATAPAD_KEYCARD_GUI.get(), DataPadKeyCardScreen::new);

//			ClientPlayerEvent.CLIENT_PLAYER_JOIN.register((arg)->{
//				SurvivalInitActions.onClientJoin(arg);
//			});
			PomkotsItemTintSources.register();
			CircuitItemProperties.register();
		}

		keyPressManager.registerClient();

		ParticleProviderRegistry.getInstance().register(PomkotsMechs.FIRE.get(), FireParticle.Provider::new);
		ParticleProviderRegistry.getInstance().register(PomkotsMechs.FLAME_JET.get(), FlameJetParticle.Provider::new);
		ParticleProviderRegistry.getInstance().register(PomkotsMechs.MISSILE_SMOKE.get(), MissileSmokeParticle.Provider::new);
		ParticleProviderRegistry.getInstance().register(PomkotsMechs.EXPLOSION_CORE.get(), ExplosionCore.Provider::new);
		ParticleProviderRegistry.getInstance().register(PomkotsMechs.SPARK.get(), SparkParticle.Provider::new);
		ParticleProviderRegistry.getInstance().register(PomkotsMechs.SPARK_ORANGE.get(), SparkParticle.Provider::new);
		ParticleProviderRegistry.getInstance().register(PomkotsMechs.SPARK_RED.get(), SparkParticle.Provider::new);
		ParticleProviderRegistry.getInstance().register(PomkotsMechs.ELECTRIC_SPARK.get(), ElectricSparkParticle.Provider::new);
		ParticleProviderRegistry.getInstance().register(PomkotsMechs.SPIRAL.get(), SpiralAttractParticle.Provider::new);
		ParticleProviderRegistry.getInstance().register(PomkotsMechs.MAGAZINE.get(), MagazineParticle.Provider::new);
		ParticleProviderRegistry.getInstance().register(PomkotsMechs.MAGAZINE_RIGHT.get(), MagazineParticle.ProviderR::new);
		ParticleProviderRegistry.getInstance().register(PomkotsMechs.MAGAZINE_LEFT.get(), MagazineParticle.ProviderL::new);
		ParticleProviderRegistry.getInstance().register(PomkotsMechs.MECH_DUST.get(), DustParticle.Provider::new);
		ParticleProviderRegistry.getInstance().register(PomkotsMechs.MECH_DUST_HEAVY.get(), DustHeavyParticle.Provider::new);
		ParticleProviderRegistry.getInstance().register(PomkotsMechs.WATER_SPLASH.get(), WaterSplashParticle.Provider::new);
		ParticleProviderRegistry.getInstance().register(PomkotsMechs.WATER_WAKE.get(), WaterSplashParticle.WakeProvider::new);
		ParticleProviderRegistry.getInstance().register(PomkotsMechs.MUZZLE_FLASH.get(), MuzzleFlashParticle.Provider::new);

		HudPipelines.init();
		PictureInPictureRendererRegistry.register(context -> new RadioPlayerPortraitRenderer());
		PictureInPictureRendererRegistry.register(ctx -> new grcmcs.minecraft.mods.pomkotsmechs.client.gui.pip.GuiItemModelRenderer());
		// FIX(26.3): the mod HUD is extracted from mixin/HudModOverlayMixin (tail of Hud.extractRenderState), see extractModHud.
		registerVanillaHudHiding();

		// PORT-NOTE(26.3): was mixin/LevelRendererMixin (LevelRenderer.renderLevel TAIL + endBatch); world overlays are now submitted
		// through Fabric's COLLECT_SUBMITS level render event.
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
			Minecraft mc = Minecraft.getInstance();
			Camera camera = mc.gameRenderer.mainCamera();
			float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
			RadarArrowRenderer.onRenderWorld(context.poseStack(), context.submitNodeCollector(), camera, partialTick);
			ScanBlockEntityHighlightRenderer.render(context.poseStack(), camera, context.submitNodeCollector());
		});
		ClientTickEvents.END_CLIENT_TICK.register(RadioCommunicationManager::tick);
		ClientTickEvents.END_CLIENT_TICK.register(MissionHudManager::tick);
		ClientTickEvents.END_CLIENT_TICK.register(MissionTargetMarkerManager::tick);
		ClientTickEvents.END_CLIENT_TICK.register(MissionAlertOverlay.INSTANCE::tick);
		ClientTickEvents.END_CLIENT_TICK.register(PomkotsSoundManager::cleanup);
		MechCameraHandler.init();
		ClientTickEvents.END_CLIENT_TICK.register(MechCameraHandler::tick);
		ClientTickEvents.END_CLIENT_TICK.register(ClientHudShake::tick);
		ClientTickEvents.END_CLIENT_TICK.register(ClientScreenShake::tick);
		ClientTickEvents.END_CLIENT_TICK.register(FlightClientController::tick);
		ClientTickEvents.END_CLIENT_TICK.register(ClientElectricSparkEmitter::tick);
		ClientTickEvents.END_CLIENT_TICK.register(
				minecraft -> ClientScanManager.clientTick()
		);

		NetworkManager.registerReceiver(NetworkManager.Side.S2C, PomkotsMechs.id(PomkotsMechs.PACKET_GENERAR_SCREEN_FADE), (buf, context) -> {
			int in = buf.readInt();
			int keep = buf.readInt();
			int out = buf.readInt();

			ScreenFadeManager.start(in, keep, out);
		});

		NetworkManager.registerReceiver(NetworkManager.Side.S2C,
				PomkotsMechs.id(PomkotsMechs.PACKET_RADIO_START), (buf, context) -> {
			RadioInterruptMode mode = buf.readEnum(RadioInterruptMode.class);
			RadioMessage message = RadioMessage.read(buf);
			context.queue(() -> RadioCommunicationManager.enqueue(message, mode));
		});

		NetworkManager.registerReceiver(NetworkManager.Side.S2C,
				PomkotsMechs.id(PomkotsMechs.PACKET_RADIO_STOP), (buf, context) ->
						context.queue(RadioCommunicationManager::stop));

		NetworkManager.registerReceiver(NetworkManager.Side.S2C,
				PomkotsMechs.id(PomkotsMechs.PACKET_MISSION_OBJECTIVE), (buf, context) -> {
			boolean active = buf.readBoolean();
			if (!active) { context.queue(MissionHudManager::clearObjective); return; }
			var mission = ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(buf);
			var stage = ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(buf);
			var objective = ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(buf);
			var progress = ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(buf);
			int remaining = buf.readVarInt() - 1;
			context.queue(() -> MissionHudManager.setObjective(mission, stage, objective, progress, remaining));
		});
		NetworkManager.registerReceiver(NetworkManager.Side.S2C,
				PomkotsMechs.id(PomkotsMechs.PACKET_MISSION_PRESENTATION), (buf, context) -> {
			String style = buf.readUtf();
			var title = ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(buf);
			var message = ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(buf);
			int duration = buf.readVarInt();
			context.queue(() -> MissionHudManager.show(style, title, message, duration));
		});
		NetworkManager.registerReceiver(NetworkManager.Side.S2C,
				PomkotsMechs.id(PomkotsMechs.PACKET_MISSION_TARGET_MARKERS), (buf, context) -> {
			int size = buf.readVarInt();
			var updates = new java.util.HashMap<java.util.UUID, MissionTargetMarkerManager.Update>();
			for (int i = 0; i < size; i++) {
				int entityId = buf.readVarInt();
				java.util.UUID uuid = buf.readUUID();
				boolean hostile = buf.readBoolean();
				var dimension = buf.readIdentifier();
				var position = new net.minecraft.world.phys.Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
				float height = buf.readFloat();
				updates.put(uuid, new MissionTargetMarkerManager.Update(entityId, hostile, dimension, position, height));
			}
			context.queue(() -> MissionTargetMarkerManager.replace(updates));
		});
		NetworkManager.registerReceiver(NetworkManager.Side.S2C,
				PomkotsMechs.id(PomkotsMechs.PACKET_MISSION_EFFECT), (buf, context) -> {
			var dimension = buf.readIdentifier();
			double x = buf.readDouble();
			double y = buf.readDouble();
			double z = buf.readDouble();
			boolean hasSound = buf.readBoolean();
			Identifier soundId = hasSound ? buf.readIdentifier() : null;
			net.minecraft.sounds.SoundSource source = hasSound
					? buf.readEnum(net.minecraft.sounds.SoundSource.class) : null;
			float volume = hasSound ? buf.readFloat() : 0.0F;
			float pitch = hasSound ? buf.readFloat() : 0.0F;
			boolean hasShake = buf.readBoolean();
			float intensity = hasShake ? buf.readFloat() : 0.0F;
			int duration = hasShake ? buf.readVarInt() : 0;
			float frequency = hasShake ? buf.readFloat() : 0.0F;
			boolean hasAlertOverlay = buf.readBoolean();
			int alertColor = hasAlertOverlay ? buf.readInt() : 0;
			float alertMaxAlpha = hasAlertOverlay ? buf.readFloat() : 0.0F;
			int alertDuration = hasAlertOverlay ? buf.readVarInt() : 0;
			int alertPeriod = hasAlertOverlay ? buf.readVarInt() : 0;
			int alertEdgeFade = hasAlertOverlay ? buf.readVarInt() : 0;
			context.queue(() -> {
				Minecraft minecraft = Minecraft.getInstance();
				if (minecraft.level == null || !minecraft.level.dimension().identifier().equals(dimension)) return;
				if (hasSound) {
					BuiltInRegistries.SOUND_EVENT.getOptional(soundId).ifPresent(sound ->
							minecraft.level.playLocalSound(x, y, z, sound, source, volume, pitch, false));
				}
				if (hasShake) {
					if (minecraft.options.getCameraType().isFirstPerson()) {
						ClientScreenShake.start(intensity, duration, frequency);
					} else {
						ClientHudShake.addShake(intensity);
					}
				}
				if (hasAlertOverlay) {
					MissionAlertOverlay.INSTANCE.start(
							alertColor, alertMaxAlpha, alertDuration, alertPeriod, alertEdgeFade);
				}
			});
		});

		NetworkManager.registerReceiver(NetworkManager.Side.S2C, PomkotsMechs.id(PomkotsMechs.PACKET_ARENA_OPENING_START), (buf, context) -> {
			ArenaCameraClient.startOpeningCamera();
		});

		NetworkManager.registerReceiver(NetworkManager.Side.S2C, PomkotsMechs.id(PomkotsMechs.PACKET_ARENA_OPENING_END), (buf, context) -> {
			ArenaCameraClient.endOpeningCamera();
		});
		NetworkManager.registerReceiver(NetworkManager.Side.S2C, PomkotsMechs.id(PomkotsMechs.PACKET_CUTSCENE_START), (buf, context) -> {
			context.queue(grcmcs.minecraft.mods.pomkotsmechs.client.misc.ClientCutsceneCamera::begin);
		});
		NetworkManager.registerReceiver(NetworkManager.Side.S2C, PomkotsMechs.id(PomkotsMechs.PACKET_CUTSCENE_END), (buf, context) -> {
			float finalYaw = buf.readFloat();
			float finalPitch = buf.readFloat();
			context.queue(() -> grcmcs.minecraft.mods.pomkotsmechs.client.misc.ClientCutsceneCamera.end(
					finalYaw, finalPitch));
		});

		NetworkManager.registerReceiver(NetworkManager.Side.S2C, PomkotsMechs.id(PomkotsMechs.PACKET_UPDATE_DATAPACK), (buf, context) -> {
			try {
				ByteArrayInputStream bais = new ByteArrayInputStream(buf.readByteArray());
				PomkotsDataPackManager.getInstance().deSerialize(bais);
				bais.close();
			} catch (Exception e) {
				PomkotsMechs.LOGGER.error("Failed to recieve datapack to client", e);
			}
		});

		NetworkManager.registerReceiver(NetworkManager.Side.S2C, PomkotsMechs.id(PomkotsMechs.PACKET_START_OPENING), (buf, context) -> {
			if (Platform.isForge()) {
				Minecraft mc = Minecraft.getInstance();
				mc.execute(()->{
					mc.gui.setScreen(new IntroNarrationScreen());
				});
			} else {
				context.queue(() -> {
					Minecraft mc = Minecraft.getInstance();
					mc.execute(() -> mc.gui.setScreen(new IntroNarrationScreen()));
				});
			}
		});

		NetworkManager.registerReceiver(NetworkManager.Side.S2C, PomkotsMechs.id(PomkotsMechs.PACKET_BGM_STATE), (buf, context) -> {
			var newState = buf.readEnum(BGMState.class);
			PomkotsBGMManager.setState(newState);
		});

		NetworkManager.registerReceiver(NetworkManager.Side.S2C, PomkotsMechs.id(PomkotsMechs.PACKET_ELECTRIC_SPARK_EMITTER), (buf, context) -> {
			Vec3 center = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
			double radius = buf.readDouble();
			int count = buf.readVarInt();
			double durationSeconds = buf.readDouble();
			context.queue(() -> ClientElectricSparkEffect.spawnOverTime(center, radius, count, durationSeconds));
		});

		NetworkManager.registerReceiver(NetworkManager.Side.S2C, PomkotsMechs.id(PomkotsMechs.PACKET_ARENA_REFRESH_RANKING), (buf, context) -> {
			Minecraft mc = Minecraft.getInstance();

			if (mc.player != null) {
				if (mc.player.containerMenu instanceof ArenaReceptionistMenu menu) {
					var data = ArenaMenuData.read(buf);

					if (menu.getArenaId() != null && menu.getArenaId().equals(data.getArenaId())) {
						menu.setRankings(data.getRankings());

						if (mc.gui.screen() instanceof ArenaReceptionistScreen screen) {
							screen.refleshData();
						}
					}
				}
			}
		});

//		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
//			if (mc.player == null || mc.level == null) return;
//
//			boolean building = true;
//
//			if (building) {
//				PlacementPreviewEntityManager.enable(mc.level);
//			} else {
//				PlacementPreviewEntityManager.disable();
//			}
//
//			PlacementPreviewEntityManager.tick(mc);
//		});
	}

	// PORT-NOTE(26.3): replaces mixin/GuiMixin (Gui.render* HEAD cancels). The vanilla HUD parts are now Fabric HUD elements,
	// so each is wrapped and skipped when the ridden PomkotsVehicle suppresses the legacy part name.
	private static final PomkotsHud POMKOTS_HUD = new PomkotsHud();

	/**
	 * FIX(26.3): 1.20.1 drew these on ClientGuiEvent.RENDER_HUD, the tail of Gui.render: after the vanilla HUD, under any open
	 * screen, and also while the HUD is hidden (F1). HudElementRegistry.addLast hangs elements on the subtitle layer, which
	 * 26.3 defers until after the screen / toasts / debug overlay and skips while the HUD is hidden with no screen open.
	 * Order is the 1.20.1 registration order (radio and mission presentation in front of the mech HUD).
	 */
	public static void extractModHud(net.minecraft.client.gui.GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker deltaTracker) {
		float partialTick = deltaTracker.getGameTimeDeltaPartialTick(false);
		POMKOTS_HUD.render(graphics, partialTick);
		MissionObjectiveHud.INSTANCE.render(graphics, partialTick);
		MissionTargetMarkerHud.INSTANCE.render(graphics, partialTick);
		MissionAlertOverlay.INSTANCE.render(graphics, partialTick);
		RadioCommunicationHud.INSTANCE.renderHud(graphics, partialTick);
		MissionPresentationHud.INSTANCE.render(graphics, partialTick);
	}

	private static void registerVanillaHudHiding() {
		hideWhen(VanillaHudElements.HOTBAR, "renderHotbar");
		hideWhen(VanillaHudElements.CROSSHAIR, "renderCrosshair");
		for (Identifier id : List.of(VanillaHudElements.HEALTH_BAR, VanillaHudElements.ARMOR_BAR, VanillaHudElements.FOOD_BAR, VanillaHudElements.AIR_BAR)) {
			hideWhen(id, "renderPlayerHealth");
		}
		hideWhen(VanillaHudElements.MOUNT_HEALTH, "renderVehicleHealth");
		// PORT-NOTE(26.3): the jump meter and the experience bar share the contextual INFO_BAR; use the legacy name of the bar that
		// 1.20.1 would show (jump meter while riding a jumpable vehicle, otherwise the experience bar). The level number belonged to
		// renderExperienceBar in 1.20.1.
		for (Identifier id : List.of(VanillaHudElements.INFO_BAR, VanillaHudElements.INFO_BAR_FOREGROUND)) {
			HudElementRegistry.replaceElement(id, original -> (graphics, deltaTracker) -> {
				var p = Minecraft.getInstance().player;
				String name = p != null && p.jumpableVehicle() != null ? "renderJumpMeter" : "renderExperienceBar";
				if (shouldCancelVanillaHud(name)) return;
				original.extractRenderState(graphics, deltaTracker);
			});
		}
		hideWhen(VanillaHudElements.EXPERIENCE_LEVEL, "renderExperienceBar");
		hideWhen(VanillaHudElements.HELD_ITEM_TOOLTIP, "renderSelectedItemName");
	}

	private static void hideWhen(Identifier vanillaId, String hudName) {
		HudElementRegistry.replaceElement(vanillaId, original -> (graphics, deltaTracker) -> {
			if (shouldCancelVanillaHud(hudName)) return;
			original.extractRenderState(graphics, deltaTracker);
		});
	}

	private static boolean shouldCancelVanillaHud(String hudName) {
		var p = Minecraft.getInstance().player;
		if (p != null && p.getVehicle() instanceof PomkotsVehicle v) {
			return !v.shouldRenderDefaultHud(hudName);
		}
		return false;
	}
}
