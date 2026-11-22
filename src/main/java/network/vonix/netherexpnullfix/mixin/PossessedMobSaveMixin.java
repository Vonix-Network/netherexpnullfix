package network.vonix.netherexpnullfix.mixin;

import net.jadenxgamer.netherexp.core.entity.PossessedMob;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps JNE's intentional null possession state serializable.
 *
 * <p>JNE's gargoyle conversion calls {@code setPossessionOf((String) null)}. Its base
 * {@code PossessedMob.addAdditionalSaveData} then passes that null to
 * {@code CompoundTag.putString}, which throws in Minecraft 1.21.1. The redirect suppresses only
 * that one invalid write and records a namespaced marker so a load restores the same null state.
 * All non-null values and unrelated NBT writes use the original path.
 */
@Mixin(value = PossessedMob.class, remap = false)
public abstract class PossessedMobSaveMixin {

    private static final String NULL_POSSESSION_MARKER = "vonix_null_possession";

    @Shadow(remap = false)
    public abstract void setPossessionOf(String possessionOf);

    @Redirect(
            method = "addAdditionalSaveData",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/nbt/CompoundTag;putString(Ljava/lang/String;Ljava/lang/String;)V",
                    remap = false
            ),
            remap = false
    )
    private void netherexpnullfix$writePossession(CompoundTag nbt, String key, String value) {
        if ("PossessionOf".equals(key) && value == null) {
            nbt.putBoolean(NULL_POSSESSION_MARKER, true);
            return;
        }
        nbt.putString(key, value);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"), remap = false)
    private void netherexpnullfix$restoreNullPossession(CompoundTag nbt, CallbackInfo ci) {
        if (nbt.getBoolean(NULL_POSSESSION_MARKER)) {
            this.setPossessionOf((String) null);
        }
    }
}
