package dev.blazenyx.replaycam;

import dev.blazenyx.replaycam.core.CameraPath;
import dev.blazenyx.replaycam.core.Clip;
import dev.blazenyx.replaycam.core.Pose;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;

public final class Exporter {
    private static List<Pose> keys;
    private static CameraPath.Style style;
    private static Scene scene;
    private static Clip source;
    private static Marker camera;
    private static ClientLevel level;
    private static Path dir;
    private static int frame, total, fps, width, height, oldChunks, oldFov;
    private static double speed;
    private static boolean oldHideGui;
    private static long readyAt;
    private static volatile boolean busy;

    private Exporter() {}

    public static boolean running() { return keys != null; }
    public static int width() { return width; }
    public static int height() { return height; }

    /** clip may be null: then only the camera path is rendered in the live world. */
    public static void start(Clip clip, List<Pose> path, CameraPath.Style s, boolean shaders) {
        Minecraft mc = Minecraft.getInstance();
        if (running() || busy || mc.level == null) return;
        if (path.size() < 2) {
            Cinema.say("Need a clip or at least 2 camera points");
            return;
        }
        if (clip != null && !clip.world.equals(Recorder.worldKey(mc))) {
            Cinema.say("This clip belongs to another world or dimension: " + clip.world);
            return;
        }
        dir = Recorder.folder().resolve("frames-" + System.currentTimeMillis());
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            e.printStackTrace();
            return;
        }
        Recorder.stop();
        keys = List.copyOf(path);
        style = s;
        source = clip;
        fps = Settings.FPS[Settings.fps];
        speed = Settings.SPEEDS[Settings.speed];
        frame = 0;
        total = CameraPath.frameCount((keys.get(keys.size() - 1).tick() - keys.get(0).tick()) / speed, fps);
        level = mc.level;
        scene = clip == null ? null : new Scene(clip, level);
        camera = new Marker(EntityType.MARKER, level);
        oldChunks = mc.options.renderDistance().get();
        oldFov = mc.options.fov().get();
        oldHideGui = mc.options.hideGui;
        mc.options.renderDistance().set(Settings.chunks);
        mc.options.fov().set(Settings.FOVS[Settings.fov]);
        mc.options.hideGui = true;
        width = Settings.SIZES[Settings.size][0];
        height = Settings.SIZES[Settings.size][1];
        mc.resizeDisplay();
        if (shaders) Shaders.apply(Settings.shader);
        readyAt = System.currentTimeMillis() + 15000;
        move();
        mc.setCameraEntity(camera);
    }

    public static void stop() {
        if (!running()) return;
        Minecraft mc = Minecraft.getInstance();
        keys = null;
        if (scene != null) scene.close();
        scene = null;
        width = height = 0;
        mc.resizeDisplay();
        Shaders.restore();
        mc.options.renderDistance().set(oldChunks);
        mc.options.fov().set(oldFov);
        mc.options.hideGui = oldHideGui;
        if (mc.player != null) mc.setCameraEntity(mc.player);
        Cinema.say("Exported " + frame + " of " + total + " frames to " + dir);
        if (frame > 1) Video.start(dir, frame, fps, source != null ? "cinematic" : "clip");
        source = null;
    }

    private static void move() {
        double tick = keys.get(0).tick() + CameraPath.frameTick(frame, fps) * speed;
        if (scene != null) scene.apply(tick);
        Pose p = CameraPath.sample(keys, tick, style);
        camera.snapTo(p.x(), p.y(), p.z(), p.yaw(), p.pitch());
        camera.setOldPosAndRot();
    }

    public static void beforeFrame() {
        if (!running()) return;
        if (Minecraft.getInstance().level != level) {
            stop();
            return;
        }
        move();
    }

    public static void afterFrame() {
        Minecraft mc = Minecraft.getInstance();
        if (!running() || busy || mc.screen != null || System.currentTimeMillis() < readyAt) return;
        busy = true;
        Path file = dir.resolve(String.format("%06d.png", frame));
        Screenshot.takeScreenshot(mc.getMainRenderTarget(), image -> CompletableFuture.runAsync(() -> {
            try (image) {
                image.writeToFile(file);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }).whenComplete((v, e) -> mc.execute(() -> {
            busy = false;
            if (running() && ++frame >= total) stop();
        })));
    }
}
