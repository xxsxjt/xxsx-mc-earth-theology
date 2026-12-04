package com.xxsx.earth.theology.mixin;

import com.xxsx.earth.theology.TheologyEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
abstract class TheologyVillagerMixin {
    @Inject(method = "updateTrades", at = @At("TAIL"))
    private void earthTheology$addProfessionTrades(ServerLevel level, CallbackInfo ci) {
        Villager self = (Villager) (Object) this;
        if (self.getOffers().isEmpty()) {
            TheologyEvents.addProfessionTrades(self, self.getVillagerData().level());
        }
    }
}

