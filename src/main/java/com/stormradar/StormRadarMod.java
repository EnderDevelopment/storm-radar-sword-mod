package com.stormradar;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod("stormradar")
public final class StormRadarMod {
    public static final String MOD_ID = "stormradar";

    /** Registry ID of the entity to track. Present when the Wither Storm Mod is installed. */
    public static final Identifier TARGET_ID = Identifier.fromNamespaceAndPath("witherstormmod", "wither_storm");

    /** Radius around the player that is scanned for the target entity, in blocks. */
    public static final double SCAN_RADIUS = 128.0;
    /** How often the action bar is updated, in ticks. */
    public static final int SCAN_INTERVAL_TICKS = 10;

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);

    /** Registry ID of the Storm Radar sword itself. */
    public static final Identifier STORM_RADAR_ID = Identifier.fromNamespaceAndPath(MOD_ID, "storm_radar");

    public static final RegistryObject<Item> STORM_RADAR = ITEMS.register("storm_radar",
            () -> new Item(ToolMaterial.IRON.applySwordProperties(
                    new Item.Properties().setId(STORM_RADAR_ID), 3.0F, -2.4F)));

    public StormRadarMod(FMLJavaModLoadingContext context) {
        ITEMS.register(context.getModBusGroup());
        BuildCreativeModeTabContentsEvent.BUS.addListener(StormRadarMod::addCreative);
        TickEvent.PlayerTickEvent.Post.BUS.addListener(StormRadarMod::onPlayerTick);
    }

    private static void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == net.minecraft.world.item.CreativeModeTabs.COMBAT) {
            event.accept(STORM_RADAR);
        }
    }

    private static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide()) {
            return;
        }
        // Action bar updates every 10 ticks (every other half-second boundary).
        if (player.tickCount % SCAN_INTERVAL_TICKS != 0) {
            return;
        }
        if (player.getMainHandItem().getItem() != STORM_RADAR.get()) {
            return;
        }

        Entity nearest = findNearestWitherStorm(player);
        if (nearest == null) {
            player.displayClientMessage(Component.literal("\u00a77Storm Radar: \u00a7fNo Wither Storm found nearby"), true);
        } else {
            double dx = nearest.getX() - player.getX();
            double dy = nearest.getY() - player.getY();
            double dz = nearest.getZ() - player.getZ();
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            player.displayClientMessage(
                    Component.literal("\u00a7bStorm Radar: \u00a7fWither Storm at \u00a7e" + String.format("%.1f", distance) + "\u00a7f blocks"), true);
        }
    }

    private static Entity findNearestWitherStorm(ServerPlayer player) {
        // Match by registry key, so nothing breaks at class-load time when the
        // Wither Storm Mod is not installed.
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        AABB box = new AABB(x - SCAN_RADIUS, y - SCAN_RADIUS, z - SCAN_RADIUS,
                x + SCAN_RADIUS, y + SCAN_RADIUS, z + SCAN_RADIUS);

        Entity nearest = null;
        double nearestDistSq = Double.MAX_VALUE;
        for (Entity entity : player.level().getEntitiesOfClass(Entity.class, box,
                e -> e.isAlive() && TARGET_ID.equals(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType())))) {
            double distSq = entity.distanceToSqr(player);
            if (distSq < nearestDistSq) {
                nearestDistSq = distSq;
                nearest = entity;
            }
        }
        return nearest;
    }
}
