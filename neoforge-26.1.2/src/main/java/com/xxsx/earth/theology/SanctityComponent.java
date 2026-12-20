package com.xxsx.earth.theology;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * T-006 earth_theology:sanctity data component on holy_water.
 */
public record SanctityComponent(TheologyGrade grade, int sanctumAtMake) {
    public static final SanctityComponent DEFAULT = new SanctityComponent(TheologyGrade.COMMON, 10);
    public static final Codec<TheologyGrade> GRADE_CODEC = Codec.STRING.xmap(
            SanctityComponent::parseGrade, TheologyGrade::id);

    public SanctityComponent {
        grade = grade == null ? TheologyGrade.COMMON : grade;
        sanctumAtMake = Math.max(10, Math.min(100, sanctumAtMake));
    }

    public static final Codec<SanctityComponent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GRADE_CODEC.optionalFieldOf("grade", TheologyGrade.COMMON).forGetter(SanctityComponent::grade),
            Codec.INT.optionalFieldOf("sanctum_at_make", 10).forGetter(SanctityComponent::sanctumAtMake)
    ).apply(instance, SanctityComponent::new));

    public static final StreamCodec<ByteBuf, SanctityComponent> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.map(SanctityComponent::parseGrade, TheologyGrade::id), SanctityComponent::grade,
            ByteBufCodecs.VAR_INT, SanctityComponent::sanctumAtMake,
            SanctityComponent::new
    );

    private static TheologyGrade parseGrade(String id) {
        for (TheologyGrade g : TheologyGrade.values()) {
            if (g.id().equalsIgnoreCase(id)) {
                return g;
            }
        }
        return TheologyGrade.COMMON;
    }
}

