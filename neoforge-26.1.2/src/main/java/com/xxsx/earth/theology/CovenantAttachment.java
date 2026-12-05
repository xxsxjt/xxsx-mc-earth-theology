package com.xxsx.earth.theology;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Persistent player Covenant attachment tracking active MC-native pantheon devotion,
 * doctrinal tension, ecumenical reconciliations, and consecrated calamity victories.
 */
public final class CovenantAttachment {
    public static final MapCodec<CovenantAttachment> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.optionalFieldOf("active_pantheon", TheologyPantheonCatalog.CREATION_ORDER)
                    .forGetter(CovenantAttachment::activePantheonId),
            Codec.STRING.optionalFieldOf("reconciled_csv", "")
                    .forGetter(CovenantAttachment::reconciledCsv),
            Codec.INT.optionalFieldOf("doctrinal_tension", 0)
                    .forGetter(CovenantAttachment::doctrinalTension),
            Codec.INT.optionalFieldOf("calamities_consecrated", 0)
                    .forGetter(CovenantAttachment::calamitiesConsecrated)
    ).apply(instance, CovenantAttachment::new));

    public static final StreamCodec<ByteBuf, CovenantAttachment> SYNC_CODEC = ByteBufCodecs.STRING_UTF8.map(
            id -> new CovenantAttachment(id, "", 0, 0),
            CovenantAttachment::activePantheonId
    );

    private String activePantheonId;
    private final Set<String> reconciledPairs;
    private int doctrinalTension;
    private int calamitiesConsecrated;

    public CovenantAttachment() {
        this(TheologyPantheonCatalog.CREATION_ORDER, "", 0, 0);
    }

    public CovenantAttachment(String activePantheonId, String reconciledCsv, int doctrinalTension, int calamitiesConsecrated) {
        this.activePantheonId = (activePantheonId == null || activePantheonId.isBlank())
                ? TheologyPantheonCatalog.CREATION_ORDER
                : activePantheonId.trim();
        this.reconciledPairs = new LinkedHashSet<>();
        if (reconciledCsv != null && !reconciledCsv.isBlank()) {
            for (String token : reconciledCsv.split(",")) {
                if (!token.isBlank()) {
                    this.reconciledPairs.add(token.trim());
                }
            }
        }
        this.doctrinalTension = Math.max(0, Math.min(100, doctrinalTension));
        this.calamitiesConsecrated = Math.max(0, calamitiesConsecrated);
    }

    public String activePantheonId() {
        return activePantheonId;
    }

    public void setActivePantheonId(String activePantheonId) {
        if (activePantheonId != null && !activePantheonId.isBlank()) {
            this.activePantheonId = activePantheonId.trim();
        }
    }

    public int doctrinalTension() {
        return doctrinalTension;
    }

    public void adjustTension(int delta) {
        this.doctrinalTension = Math.max(0, Math.min(100, this.doctrinalTension + delta));
    }

    public void clearTension() {
        this.doctrinalTension = 0;
    }

    public int calamitiesConsecrated() {
        return calamitiesConsecrated;
    }

    public void incrementCalamities() {
        this.calamitiesConsecrated++;
    }

    public boolean isReconciledWith(String otherPantheonId) {
        return otherPantheonId != null && reconciledPairs.contains(otherPantheonId.trim());
    }

    public void markReconciled(String otherPantheonId) {
        if (otherPantheonId != null && !otherPantheonId.isBlank()) {
            reconciledPairs.add(otherPantheonId.trim());
        }
    }

    public void reconcileAllRegistered() {
        for (TheologyPantheonCatalog.PantheonProfile p : TheologyPantheonCatalog.all()) {
            reconciledPairs.add(p.id());
        }
        this.doctrinalTension = 0;
    }

    public String reconciledCsv() {
        return String.join(",", reconciledPairs);
    }
}
