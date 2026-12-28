package com.structuretravel.scroll;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

import java.util.Optional;

/*
 * 2026-12-28 cursor edit: scroll data + realtime fail counter (0.3)
 */
public record ScrollData(
		ScrollKind kind,
		Optional<Identifier> structureId,
		Optional<GlobalPos> anchor,
		Optional<GlobalPos> destination,
		int realtimeFails
) {
	public static final ScrollData EMPTY_GAMBLER = new ScrollData(
			ScrollKind.GAMBLER, Optional.empty(), Optional.empty(), Optional.empty(), 0
	);

	public static final Codec<ScrollData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			ScrollKind.CODEC.fieldOf("kind").forGetter(ScrollData::kind),
			Identifier.CODEC.optionalFieldOf("structure_id").forGetter(ScrollData::structureId),
			GlobalPos.CODEC.optionalFieldOf("anchor").forGetter(ScrollData::anchor),
			GlobalPos.CODEC.optionalFieldOf("destination").forGetter(ScrollData::destination),
			Codec.INT.optionalFieldOf("realtime_fails", 0).forGetter(ScrollData::realtimeFails)
	).apply(instance, ScrollData::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, ScrollData> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.fromCodec(ScrollKind.CODEC),
			ScrollData::kind,
			ByteBufCodecs.optional(Identifier.STREAM_CODEC),
			ScrollData::structureId,
			ByteBufCodecs.optional(GlobalPos.STREAM_CODEC),
			ScrollData::anchor,
			ByteBufCodecs.optional(GlobalPos.STREAM_CODEC),
			ScrollData::destination,
			ByteBufCodecs.VAR_INT,
			ScrollData::realtimeFails,
			ScrollData::new
	);

	public static ScrollData realtime(Identifier structureId) {
		return new ScrollData(ScrollKind.REALTIME, Optional.of(structureId), Optional.empty(), Optional.empty(), 0);
	}

	public static ScrollData anchored(Identifier structureId, GlobalPos anchor, Optional<GlobalPos> destination) {
		return new ScrollData(ScrollKind.ANCHORED, Optional.of(structureId), Optional.of(anchor), destination, 0);
	}

	public ScrollData withRealtimeFails(int fails) {
		return new ScrollData(kind, structureId, anchor, destination, Math.max(0, fails));
	}
}
