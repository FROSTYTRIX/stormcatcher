package net.frostytrix.stormcatcher.registry;

import java.util.function.Supplier;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.progression.LichtenbergMarks;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Per-entity data. The cloud jump is transient (not saved): it resets on landing anyway. Each side keeps its own copy,
 * so the client can predict a cloud jump while the server validates it.
 * Lichtenberg Marks are saved with the player, survive death, and are synced to clients by {@link LichtenbergMarks}.
 */
public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Stormcatcher.MOD_ID);

    /** Whether the Cloud in a Bottle jump has been spent since the player last stood on the ground. */
    public static final Supplier<AttachmentType<Boolean>> CLOUD_JUMP_USED = ATTACHMENT_TYPES.register("cloud_jump_used",
            () -> AttachmentType.builder(() -> false).build());

    /** A player's Lichtenberg scars: how many, and when the last one bloomed. */
    public static final Supplier<AttachmentType<LichtenbergMarks.Marks>> LICHTENBERG_MARKS = ATTACHMENT_TYPES.register("lichtenberg_marks",
            () -> AttachmentType.builder(() -> LichtenbergMarks.Marks.NONE).serialize(LichtenbergMarks.Marks.CODEC).copyOnDeath().build());

    private ModAttachments() {
    }
}
