package cn.wangguan.commandhelper.model;

/** Safety rules for hotkey-triggered commands. Pure decisions so they can be unit tested without Minecraft. */
public final class ShortcutRules {
    private ShortcutRules() {}

    /** Commands with a warning must still be confirmed on the preview screen instead of sending immediately. */
    public static boolean requiresConfirmation(CommandSpec spec) {
        return !spec.warning().isEmpty();
    }

    /** Coordinate commands are tied to the dimension they were saved in. */
    public static boolean positionScoped(CommandSpec spec) {
        return spec.fields().stream().anyMatch(field ->
            field.kind() == FieldSpec.Kind.POSITION || field.kind() == FieldSpec.Kind.BLOCK_POSITION);
    }

    /** A shortcut only runs for the same account/server (and same dimension for coordinate commands). */
    public static boolean matchesScope(CommandSpec spec, LibraryStore.Shortcut shortcut, String serverScope, String dimension) {
        if (serverScope == null || dimension == null || !shortcut.serverScope().equals(serverScope)) return false;
        return !positionScoped(spec) || shortcut.dimension().equals(dimension);
    }
}
