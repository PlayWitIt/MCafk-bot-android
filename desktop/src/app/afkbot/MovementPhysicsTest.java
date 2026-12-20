package app.afkbot;

import java.io.FileInputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

/** Offline regression for Play's auto-jump against a clear, one-block obstacle. */
public final class MovementPhysicsTest {
    private static int passed, failed;

    public static void main(String[] args) throws Exception {
        ProtoDef.VersionData vd = ProtoDef.load(new FileInputStream("app/src/main/assets/proto/774.json"));
        Hub.versionData = vd;
        Shapes.setVersion(vd);
        int table = -1;
        for (int i = 0; i < Proto.PROTOCOLS.length; i++) if (Proto.PROTOCOLS[i] == 774) table = i;
        if (table < 0) throw new IllegalStateException("protocol 774 is missing");
        MapData.setVersion(table, 774);
        MapData.setDimension("minecraft:overworld");

        int grass = blockState(vd, "grass_block"), stone = blockState(vd, "stone");
        if (grass < 0 || stone < 0) throw new IllegalStateException("test block states are missing");

        double[] manual = run(grass, stone, false);
        check("manual jump mode stops at a full-block obstacle", manual[0] < 10.0 && Math.abs(manual[1] + 60) < 0.01);

        double[] automatic = run(grass, stone, true);
        check("auto-jump climbs and clears the full block", automatic[0] > 10.3 && automatic[2] > -59);
        check("auto-jump lands safely on the lower floor after clearing the block",
                Math.abs(automatic[1] + 60) < 0.01 && automatic[3] == 1);
        System.out.println("DONE: " + passed + " passed, " + failed + " failed");
        System.exit(failed == 0 ? 0 : 1);
    }

    private static double[] run(int grass, int stone, boolean autoJump) throws Exception {
        MapData.clear();
        GameState.reset();
        GameState.autoJump = autoJump;
        MapData.Chunk chunk = new MapData.Chunk();
        chunk.secs = new MapData.Section[24];
        for (int sy = 0; sy < chunk.secs.length; sy++) {
            MapData.Section section = new MapData.Section();
            section.direct = new int[4096];
            if (sy == 0) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) section.direct[(3 * 16 + z) * 16 + x] = grass;
                }
                for (int z = 5; z <= 10; z++) section.direct[(4 * 16 + z) * 16 + 10] = stone;
            }
            chunk.secs[sy] = section;
        }
        Field chunksField = MapData.class.getDeclaredField("CHUNKS");
        chunksField.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<Long, MapData.Chunk> chunks = (Map<Long, MapData.Chunk>) chunksField.get(null);
        chunks.put(MapData.key(0, 0), chunk);

        Bot bot = new Bot(new Bot.Config(), null);
        set(bot, "x", 8.5);
        set(bot, "y", -60.0);
        set(bot, "z", 8.5);
        set(bot, "yaw", -90f);
        set(bot, "lookYaw", -90f);
        set(bot, "inForward", 1f);
        set(bot, "manual", true);
        set(bot, "onGroundM", true);
        Method step = Bot.class.getDeclaredMethod("physicsStep");
        step.setAccessible(true);
        double maxY = getDouble(bot, "y");
        for (int i = 0; i < 60; i++) {
            step.invoke(bot);
            maxY = Math.max(maxY, getDouble(bot, "y"));
        }
        return new double[]{getDouble(bot, "x"), getDouble(bot, "y"), maxY, getBoolean(bot, "onGroundM") ? 1 : 0};
    }

    private static int blockState(ProtoDef.VersionData vd, String name) {
        for (int i = 0; i < vd.blockIds.length; i++) if (vd.blockIds[i].equals(name)) return vd.blockMin[i];
        return -1;
    }

    private static void set(Bot bot, String name, Object value) throws Exception {
        Field f = Bot.class.getDeclaredField(name);
        f.setAccessible(true);
        f.set(bot, value);
    }

    private static double getDouble(Bot bot, String name) throws Exception {
        Field f = Bot.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.getDouble(bot);
    }

    private static boolean getBoolean(Bot bot, String name) throws Exception {
        Field f = Bot.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.getBoolean(bot);
    }

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS " : "FAIL ") + name);
        if (ok) passed++;
        else failed++;
    }
}
