package lastbastion.core.gear;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * The weapon component {@code lastbastion_core:weapon} (never rename). Every field is optional with a default,
 * so a field added later still loads old items. No stat is baked into the stack: stats come from this plus GearData.
 *
 * @param level   the +N, 0..10
 * @param fails   failstacks of this item
 * @param quality quality id from quality.json, set once by the smith
 * @param smith   smith's name, set once
 * @param smithId smith's uuid, set once
 * @param design  designer slot; gear only stores and copies it
 */
public record WeaponData(int level, int fails, Optional<ResourceLocation> quality,
                         Optional<String> smith, Optional<UUID> smithId, Optional<ResourceLocation> design) {
    public static final int MAX_LEVEL = 10;
    public static final WeaponData EMPTY = new WeaponData(0, 0, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());

    public static final Codec<WeaponData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("level", 0).forGetter(WeaponData::level),
            Codec.INT.optionalFieldOf("fails", 0).forGetter(WeaponData::fails),
            ResourceLocation.CODEC.optionalFieldOf("quality").forGetter(WeaponData::quality),
            Codec.STRING.optionalFieldOf("smith").forGetter(WeaponData::smith),
            UUIDUtil.CODEC.optionalFieldOf("smith_id").forGetter(WeaponData::smithId),
            ResourceLocation.CODEC.optionalFieldOf("design").forGetter(WeaponData::design)
    ).apply(i, WeaponData::new));

    public static final StreamCodec<ByteBuf, WeaponData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WeaponData::level,
            ByteBufCodecs.VAR_INT, WeaponData::fails,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), WeaponData::quality,
            ByteBufCodecs.optional(ByteBufCodecs.stringUtf8(64)), WeaponData::smith,
            ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), WeaponData::smithId,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), WeaponData::design,
            WeaponData::new);

    public WeaponData {
        level = Math.max(0, Math.min(MAX_LEVEL, level));
        fails = Math.max(0, fails);
    }

    public WeaponData withLevel(int newLevel) {
        return new WeaponData(newLevel, fails, quality, smith, smithId, design);
    }

    public WeaponData withFails(int newFails) {
        return new WeaponData(level, newFails, quality, smith, smithId, design);
    }

    public WeaponData withQuality(ResourceLocation id) {
        return new WeaponData(level, fails, Optional.ofNullable(id), smith, smithId, design);
    }

    public WeaponData withSmith(String name, UUID id) {
        return new WeaponData(level, fails, quality, Optional.ofNullable(name), Optional.ofNullable(id), design);
    }

    public WeaponData withDesign(ResourceLocation id) {
        return new WeaponData(level, fails, quality, smith, smithId, Optional.ofNullable(id));
    }
}
