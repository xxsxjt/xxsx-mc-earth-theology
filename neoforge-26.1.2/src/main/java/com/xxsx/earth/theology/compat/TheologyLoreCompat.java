package com.xxsx.earth.theology.compat;

import com.xxsx.earth.lore.api.Grade;
import com.xxsx.earth.lore.api.GradeAccess;
import com.xxsx.earth.lore.api.LoreApi;
import com.xxsx.earth.lore.api.LoreLearnedEvent;
import com.xxsx.earth.lore.api.StudyResult;
import com.xxsx.earth.lore.data.LoreText;
import com.xxsx.earth.lore.registry.LoreContent;
import com.xxsx.earth.theology.EarthTheology;
import com.xxsx.earth.theology.PietyAttachment;
import com.xxsx.earth.theology.SanctityComponent;
import com.xxsx.earth.theology.SanctumFieldSavedData;
import com.xxsx.earth.theology.TheologyBlockEntities;
import com.xxsx.earth.theology.TheologyGrade;
import com.xxsx.earth.theology.TheologyLoreIntegration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Isolated optional Earth: Lore bridge loaded ONLY via reflection when earth_lore is installed.
 */
public final class TheologyLoreCompat implements TheologyLoreIntegration.LoreHooks {
    public TheologyLoreCompat() {}

    @Override
    public void register(IEventBus modBus) {
        modBus.addListener(TheologyLoreCompat::onCommonSetup);
        NeoForge.EVENT_BUS.addListener(TheologyLoreCompat::onLoreLearned);
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            LoreApi.registerCondition("sanctum", (level, pos) ->
                    SanctumFieldSavedData.get(level).getSanctumAt(level, pos));
            LoreApi.registerGradeAccess(new GradeAccess() {
                @Override
                public Optional<Grade> read(ItemStack stack) {
                    SanctityComponent comp = stack.get(EarthTheology.SANCTITY.get());
                    return comp == null ? Optional.empty() : Optional.of(toLoreGrade(comp.grade()));
                }

                @Override
                public ItemStack write(ItemStack stack, Grade grade) {
                    SanctityComponent comp = stack.get(EarthTheology.SANCTITY.get());
                    if (comp != null && grade != null) {
                        stack.set(EarthTheology.SANCTITY.get(),
                                new SanctityComponent(TheologyGrade.byId(grade.id()), comp.sanctumAtMake()));
                    }
                    return stack;
                }
            });
        });
    }

    private static Grade toLoreGrade(TheologyGrade g) {
        if (g == null) return Grade.COMMON;
        for (Grade lg : Grade.values()) {
            if (lg.id().equals(g.id())) return lg;
        }
        return Grade.COMMON;
    }

    private static void onLoreLearned(LoreLearnedEvent event) {
        if (event.source() != LoreLearnedEvent.Source.STUDY) {
            return;
        }
        ServerPlayer player = event.player();
        if (isReadingScripture(player)) {
            PietyAttachment piety = player.getData(EarthTheology.PIETY.get());
            piety.addPiety(1);
            player.setData(EarthTheology.PIETY.get(), piety);
        }
    }

    private static boolean isReadingScripture(ServerPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            if (player.getItemInHand(hand).is(EarthTheology.SCRIPTURE_SCROLL.get())) {
                return true;
            }
        }
        var level = player.level();
        var origin = player.blockPosition();
        for (int dx = -6; dx <= 6; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -6; dz <= 6; dz++) {
                    var p = origin.offset(dx, dy, dz);
                    if (level.getBlockEntity(p) instanceof TheologyBlockEntities.ScriptureLecternBlockEntity lecternBe) {
                        if (lecternBe.scroll().is(EarthTheology.SCRIPTURE_SCROLL.get())) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    @Override
    public boolean knows(ServerPlayer player, Identifier nodeId) {
        return LoreApi.knows(player, nodeId);
    }

    @Override
    public boolean knows(UUID playerId, Identifier nodeId) {
        return LoreApi.knows(playerId, nodeId);
    }

    @Override
    public boolean beginStudy(ServerPlayer player, ItemStack scroll) {
        StudyResult res = LoreApi.beginStudy(player, scroll);
        return res.started();
    }

    @Override
    public void attachLoreText(ItemStack stack, Identifier node, String authorName) {
        stack.set(LoreContent.LORE_TEXT.get(), new LoreText(
                List.of(node),
                TheologyLoreIntegration.DISCIPLINE_THE,
                "earth_theology:scripture_scroll",
                Optional.empty(),
                authorName == null ? "" : authorName,
                0
        ));
    }
}
