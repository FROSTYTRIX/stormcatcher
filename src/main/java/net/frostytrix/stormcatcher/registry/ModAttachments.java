package net.frostytrix.stormcatcher.registry;

import java.util.function.Supplier;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.progression.LichtenbergMarks;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Per-entity data. Static buildup and the cloud jump are transient (not saved): static fades and a mid-air jump resets
 * on landing anyway. Each side keeps its own copy, so the client can predict a cloud jump while the server validates it.
 * Lichtenberg Marks are saved with the player, survive death, and are synced to clients by {@link LichtenbergMarks}.
 */
public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Stormcatcher.MOD_ID);

    /** Ticks of static built up by sprinting over wool in dry weather; see {@code DryStatic}. */
    public static final Supplier<AttachmentType<Integer>> STATIC_BUILDUP = ATTACHMENT_TYPES.register("static_buildup",
            () -> AttachmentType.builder(() -> 0).build());

    /** Whether the Cloud in a Bottle jump has been spent since the player last stood on the ground. */
    public static final Supplier<AttachmentType<Boolean>> CLOUD_JUMP_USED = ATTACHMENT_TYPES.register("cloud_jump_used",
            () -> AttachmentType.builder(() -> false).build());

    /** A player's Lichtenberg scars: how many, and when the last one bloomed. */
    public static final Supplier<AttachmentType<LichtenbergMarks.Marks>> LICHTENBERG_MARKS = ATTACHMENT_TYPES.register("lichtenberg_marks",
            () -> AttachmentType.builder(() -> LichtenbergMarks.Marks.NONE).serialize(LichtenbergMarks.Marks.CODEC).copyOnDeath().build());

    private ModAttachments() {
    }
}
