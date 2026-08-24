package net.cpsmod;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mirrors {@link CpsTracker} but per remote player, driven by the arm-swing
 * animation packets the server broadcasts whenever a nearby player attacks
 * or swings their hand. This is the same signal every "who's autoclicking"
 * overlay uses, since we can't see other players' raw input — only the
 * resulting animation.
 */
public class PlayerCpsTracker {

    public static final PlayerCpsTracker INSTANCE = new PlayerCpsTracker();

    private static final long WINDOW_MS = 1000L;
    /** Drop a player's history if we haven't seen a swing from them in this long. */
    private static final long IDLE_CLEANUP_MS = 5000L;

    private final Map<UUID, Deque<Long>> swings = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> lastCps = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastSeen = new ConcurrentHashMap<>();

    private PlayerCpsTracker() {
    }

    public void onSwing(UUID playerId) {
        long now = System.currentTimeMillis();
        swings.computeIfAbsent(playerId, id -> new ArrayDeque<>()).addLast(now);
        lastSeen.put(playerId, now);
    }

    /** Call once per client tick to prune old swings and recompute each tracked player's CPS. */
    public void update() {
        long now = System.currentTimeMillis();

        for (Map.Entry<UUID, Deque<Long>> entry : swings.entrySet()) {
            Deque<Long> deque = entry.getValue();
            while (!deque.isEmpty() && now - deque.peekFirst() > WINDOW_MS) {
                deque.pollFirst();
            }
            lastCps.put(entry.getKey(), deque.size());
        }

        // Forget players we haven't seen swing in a while so the map doesn't grow forever.
        lastSeen.entrySet().removeIf(e -> {
            if (now - e.getValue() > IDLE_CLEANUP_MS) {
                UUID id = e.getKey();
                swings.remove(id);
                lastCps.remove(id);
                return true;
            }
            return false;
        });
    }

    public int getCps(UUID playerId) {
        return lastCps.getOrDefault(playerId, 0);
    }

    public Map<UUID, Integer> getAllCps() {
        return lastCps;
    }
}
