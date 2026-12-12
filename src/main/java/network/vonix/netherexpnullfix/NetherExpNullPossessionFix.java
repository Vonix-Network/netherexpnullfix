package network.vonix.netherexpnullfix;

import net.jadenxgamer.netherexp.core.entity.PossessedMob;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Compatibility patch for Jaden's Nether Expansion 2.4.0-2.4.1.
 *
 * <p>The actual patch is the server-safe mixin in {@code PossessedMobSaveMixin}. This entrypoint
 * intentionally registers no blocks, items, entities, payloads, commands, or gameplay events in
 * normal operation.
 */
@Mod(NetherExpNullPossessionFix.MODID)
public final class NetherExpNullPossessionFix {

    public static final String MODID = "netherexpnullfix";
    private static final Logger LOGGER = LoggerFactory.getLogger(MODID);
    private static final String SELF_TEST_PROPERTY = "netherexpnullfix.selftest";
    private static final String NULL_POSSESSION_MARKER = "vonix_null_possession";

    public NetherExpNullPossessionFix(IEventBus modBus, ModContainer container) {
        LOGGER.info("[{}] active for Jaden's Nether Expansion 2.4.0-2.4.1: null PossessionOf NBT is guarded", MODID);
        if (Boolean.getBoolean(SELF_TEST_PROPERTY)) {
            NeoForge.EVENT_BUS.addListener(this::runSelfTest);
            LOGGER.info("[{}] opt-in runtime self-test enabled", MODID);
        }
    }

    /**
     * Opt-in runtime gate used by the development build only. It exercises both the save wrapper
     * and the load-side marker restoration against a real NeoForge server and then halts that
     * disposable server. Normal servers never register this listener.
     */
    private void runSelfTest(ServerStartedEvent event) {
        EntityType<?> entityType = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("netherexp:vessel"));
        if (entityType == null) {
            throw new IllegalStateException("netherexp:vessel is not registered");
        }

        Entity entity = entityType.create(event.getServer().overworld());
        if (!(entity instanceof PossessedMob possessedMob)) {
            throw new IllegalStateException("netherexp:vessel is not a PossessedMob");
        }
        possessedMob.setPossessionOf((String) null);

        CompoundTag saved = entity.saveWithoutId(new CompoundTag());
        if (!saved.getBoolean(NULL_POSSESSION_MARKER) || saved.contains("PossessionOf")) {
            throw new IllegalStateException("null PossessionOf was not serialized through the safe marker path: " + saved);
        }

        Entity loadedEntity = entityType.create(event.getServer().overworld());
        if (!(loadedEntity instanceof PossessedMob loadedPossessedMob)) {
            throw new IllegalStateException("second netherexp:vessel is not a PossessedMob");
        }
        loadedEntity.load(saved);
        if (loadedPossessedMob.getPossessionOf() != null || saved.contains(NULL_POSSESSION_MARKER)) {
            throw new IllegalStateException("null PossessionOf was not restored and consumed after load: "
                    + loadedPossessedMob.getPossessionOf() + ", tag=" + saved);
        }

        Entity explicitEntity = entityType.create(event.getServer().overworld());
        if (!(explicitEntity instanceof PossessedMob explicitPossessedMob)) {
            throw new IllegalStateException("third netherexp:vessel is not a PossessedMob");
        }
        CompoundTag explicit = new CompoundTag();
        explicit.putString("PossessionOf", "minecraft:skeleton");
        explicit.putBoolean(NULL_POSSESSION_MARKER, true);
        explicitEntity.load(explicit);
        if (!"minecraft:skeleton".equals(explicitPossessedMob.getPossessionOf())
                || explicit.contains(NULL_POSSESSION_MARKER)) {
            throw new IllegalStateException("explicit PossessionOf was overwritten or marker was not consumed: "
                    + explicitPossessedMob.getPossessionOf() + ", tag=" + explicit);
        }

        Entity nonNullEntity = entityType.create(event.getServer().overworld());
        if (!(nonNullEntity instanceof PossessedMob nonNullPossessedMob)) {
            throw new IllegalStateException("fourth netherexp:vessel is not a PossessedMob");
        }
        nonNullPossessedMob.setPossessionOf("minecraft:skeleton");
        CompoundTag nonNullSaved = nonNullEntity.saveWithoutId(new CompoundTag());
        if (!"minecraft:skeleton".equals(nonNullSaved.getString("PossessionOf"))
                || nonNullSaved.contains(NULL_POSSESSION_MARKER)) {
            throw new IllegalStateException("non-null PossessionOf did not pass through unchanged: " + nonNullSaved);
        }

        LOGGER.info("[{}] PASS: null PossessionOf saves without NPE, restores as null, and preserves explicit/non-null values", MODID);
        event.getServer().halt(false);
    }
}
