package dev.blazenyx.replaycam;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.jcodec.api.awt.AWTSequenceEncoder;

/** Encodes the exported PNG frames into an MP4 in the game root folder. Pure Java, no ffmpeg. */
public final class Video {
    private Video() {}

    public static void start(Path frames, int count, int fps, String label) {
        Path out = FabricLoader.getInstance().getGameDir()
                .resolve("replaycam-" + label + "-" + System.currentTimeMillis() + ".mp4");
        new Thread(() -> {
            String message;
            try {
                encode(frames, count, fps, out);
                message = "Video saved: " + out;
            } catch (Exception e) {
                e.printStackTrace();
                message = "Video failed. PNG frames are in " + frames;
            }
            String text = message;
            Minecraft.getInstance().execute(() -> Cinema.say(text));
        }, "replaycam-video").start();
    }

    private static void encode(Path frames, int count, int fps, Path out) throws IOException {
        AWTSequenceEncoder enc = AWTSequenceEncoder.createSequenceEncoder(out.toFile(), fps);
        try {
            for (int i = 0; i < count; i++) {
                File f = frames.resolve(String.format("%06d.png", i)).toFile();
                BufferedImage src = ImageIO.read(f);
                if (src == null) continue;
                BufferedImage rgb = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_3BYTE_BGR);
                Graphics2D g = rgb.createGraphics();
                g.drawImage(src, 0, 0, null);
                g.dispose();
                enc.encodeImage(rgb);
            }
        } finally {
            enc.finish();
        }
    }
}
