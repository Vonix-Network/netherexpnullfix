package network.vonix.netherexpnullfix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.jadenxgamer.netherexp.core.entity.PossessedMob;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps JNE's intentional null possession state serializable.
 *
 * <p>JNE's gargoyle conversion calls {@code setPossessionOf((String) null)}. Its base
 * {@code PossessedMob.addAdditionalSaveData} then passes that null to
 * {@code CompoundTag.putString}, which throws in Minecraft 1.21.1. The wrapper suppresses only
 * that one invalid write and records a namespaced marker so a load restores the same null state.
 * All non-null values and unrelated NBT writes call the original operation unchanged.
 */
@Mixin(value = PossessedMob.class, remap = false)
public abstract class PossessedMobSaveMixin {

    private static final String NULL_POSSESSION_MARKER = "vonix_null_possession";

    @Shadow(remap = false)
    public abstract void setPossessionOf(String possessionOf);

    @WrapOperation(
            method = "addAdditionalSaveData",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/nbt/CompoundTag;putString(Ljava/lang/String;Ljava/lang/String;)V",
                    remap = false
            ),
            remap = false
    )
    private void netherexpnullfix$writePossession(
            CompoundTag nbt,
            String key,
            String value,
            Operation<Void> original
    ) {
        if ("PossessionOf".equals(key) && value == null) {
            nbt.putBoolean(NULL_POSSESSION_MARKER, true);
            return;
        }
        original.call(nbt, key, value);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"), remap = false)
    private void netherexpnullfix$restoreNullPossession(CompoundTag nbt, CallbackInfo ci) {
        if (nbt.getBoolean(NULL_POSSESSION_MARKER)) {
            if (!nbt.contains("PossessionOf")) {
                this.setPossessionOf((String) null);
            }
            nbt.remove(NULL_POSSESSION_MARKER);
        }
    }
}
