package dev.guildcraft.guild;

public record ActionResult(boolean success, String key, Object... args) {
    public static ActionResult ok(String key, Object... args) {
        return new ActionResult(true, key, args);
    }

    public static ActionResult error(String key, Object... args) {
        return new ActionResult(false, key, args);
    }
}
