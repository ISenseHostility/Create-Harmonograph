package dev.createharmonograph.picture;

import com.mojang.serialization.Codec;

import net.minecraft.util.StringRepresentable;

/** What is around a drawing that hangs somewhere. {@link FrameItems} knows what you need for each of them. */
public enum Frame implements StringRepresentable {

	WOOD("wood"),
	BRASS("brass");

	public static final Codec<Frame> CODEC = StringRepresentable.fromEnum(Frame::values);

	/** How it is saved, and the name of its texture. */
	private final String name;

	Frame(String name) {
		this.name = name;
	}

	@Override
	public String getSerializedName() {
		return name;
	}
}
