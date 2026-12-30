package dev.blazenyx.replaycam;

public final class Settings {
    public static final int[][] SIZES = {{1920, 1080}, {2560, 1440}, {3840, 2160}};
    public static final String[] SIZE_NAMES = {"1080p", "2K", "4K"};
    public static final int[] FPS = {30, 60, 120};
    public static final double[] SPEEDS = {1.0, 0.5, 0.25};
    public static final int[] FOVS = {70, 50, 30, 90, 110};

    public static int size = 0, fps = 2, speed = 0, fov = 0, chunks = 32;
    /** File or folder name inside shaderpacks, or null to leave shaders as they are. */
    public static String shader;

    private Settings() {}
}
