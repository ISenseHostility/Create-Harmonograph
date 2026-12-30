package dev.createharmonograph.version;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Saving and loading, which is written differently in other versions of Minecraft. */
public abstract class VersionedBlockEntity extends SmartBlockEntity {

	protected VersionedBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		writeData(tag);
		super.write(tag, registries, clientPacket);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		readData(tag, clientPacket);
	}

	@Override
	public void writeSafe(CompoundTag tag, HolderLookup.Provider registries) {
		super.writeSafe(tag, registries);
		writeSafeData(tag);
	}

	protected abstract void writeData(CompoundTag tag);

	/** The part that a schematic may copy. */
	protected void writeSafeData(CompoundTag tag) {}

	/** @param fromServer whether the server sent this to a player, instead of loading it from the world */
	protected abstract void readData(CompoundTag tag, boolean fromServer);

	protected static <T> void put(CompoundTag tag, String name, Codec<T> codec, @Nullable T value) {
		if (value != null)
			codec.encodeStart(NbtOps.INSTANCE, value)
				.result()
				.ifPresent(encoded -> tag.put(name, encoded));
	}

	@Nullable
	protected static <T> T get(CompoundTag tag, String name, Codec<T> codec) {
		return tag.contains(name) ? codec.parse(NbtOps.INSTANCE, tag.get(name))
			.result()
			.orElse(null) : null;
	}
}
