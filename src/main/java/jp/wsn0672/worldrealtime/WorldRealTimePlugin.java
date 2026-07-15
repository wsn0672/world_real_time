package jp.wsn0672.worldrealtime;

import java.time.DateTimeException;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import org.bukkit.GameRule;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class WorldRealTimePlugin extends JavaPlugin implements TabExecutor {
    private static final long MINECRAFT_DAY_TICKS = 24_000L;
    private static final long SECONDS_PER_DAY = 86_400L;
    private static final long MINECRAFT_DAY_START_OFFSET_SECONDS = 21_600L;

    private BukkitTask syncTask;
    private ZoneId zoneId;
    private long syncIntervalTicks;
    private Set<String> syncedWorlds;
    private boolean disableDaylightCycle;
    private boolean logStatus;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadSettings();

        var command = getCommand("worldrealtime");
        if (command != null) {
            command.setExecutor(this);
            command.setTabCompleter(this);
        }

        startSyncTask();
    }

    @Override
    public void onDisable() {
        stopSyncTask();
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (!sender.hasPermission("worldrealtime.command")) {
            sender.sendMessage("You do not have permission to use this command.");
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("status")) {
            sendStatus(sender);
            return true;
        }

        if (args[0].equalsIgnoreCase("reload")) {
            reloadConfig();
            loadSettings();
            startSyncTask();
            sender.sendMessage("WorldRealTime reloaded.");
            sendStatus(sender);
            return true;
        }

        sender.sendMessage("Usage: /" + label + " <reload|status>");
        return true;
    }

    @Override
    public @NotNull java.util.List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String alias,
            @NotNull String[] args
    ) {
        if (args.length == 1) {
            var prefix = args[0].toLowerCase(Locale.ROOT);
            return java.util.List.of("reload", "status").stream()
                    .filter(option -> option.startsWith(prefix))
                    .toList();
        }
        return java.util.List.of();
    }

    private void loadSettings() {
        zoneId = parseZoneId(getConfig().getString("timezone", "system"));
        syncIntervalTicks = Math.max(1L, getConfig().getLong("sync-interval-ticks", 20L));
        syncedWorlds = new HashSet<>(getConfig().getStringList("worlds"));
        disableDaylightCycle = getConfig().getBoolean("disable-daylight-cycle", true);
        logStatus = getConfig().getBoolean("log-status", true);
    }

    private ZoneId parseZoneId(@Nullable String configuredZone) {
        if (configuredZone == null || configuredZone.isBlank() || configuredZone.equalsIgnoreCase("system")) {
            return ZoneId.systemDefault();
        }

        try {
            return ZoneId.of(configuredZone);
        } catch (DateTimeException exception) {
            getLogger().warning("Invalid timezone '" + configuredZone + "'. Falling back to system timezone.");
            return ZoneId.systemDefault();
        }
    }

    private void startSyncTask() {
        stopSyncTask();
        syncWorldTimes();
        syncTask = getServer().getScheduler().runTaskTimer(this, this::syncWorldTimes, syncIntervalTicks, syncIntervalTicks);

        if (logStatus) {
            getLogger().info("Syncing " + describeWorldTarget() + " to real time in " + zoneId + ".");
        }
    }

    private void stopSyncTask() {
        if (syncTask != null) {
            syncTask.cancel();
            syncTask = null;
        }
    }

    private void syncWorldTimes() {
        long minecraftTime = currentMinecraftTime();

        for (World world : getServer().getWorlds()) {
            if (!shouldSync(world)) {
                continue;
            }

            if (disableDaylightCycle) {
                world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
            }
            world.setTime(minecraftTime);
        }
    }

    private boolean shouldSync(World world) {
        return syncedWorlds.isEmpty() || syncedWorlds.contains(world.getName());
    }

    private long currentMinecraftTime() {
        LocalTime realTime = ZonedDateTime.now(zoneId).toLocalTime();
        long secondsSinceMidnight = realTime.toSecondOfDay();
        long minecraftSeconds = Math.floorMod(secondsSinceMidnight - MINECRAFT_DAY_START_OFFSET_SECONDS, SECONDS_PER_DAY);
        return minecraftSeconds * MINECRAFT_DAY_TICKS / SECONDS_PER_DAY;
    }

    private void sendStatus(CommandSender sender) {
        sender.sendMessage("WorldRealTime status:");
        sender.sendMessage("- timezone: " + zoneId);
        sender.sendMessage("- minecraft time: " + currentMinecraftTime());
        sender.sendMessage("- sync interval ticks: " + syncIntervalTicks);
        sender.sendMessage("- worlds: " + describeWorldTarget());
        sender.sendMessage("- disable daylight cycle: " + disableDaylightCycle);
    }

    private String describeWorldTarget() {
        if (syncedWorlds.isEmpty()) {
            return "all worlds";
        }
        return String.join(", ", syncedWorlds);
    }
}
