package dev.radion.client;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

import javax.imageio.ImageIO;


public final class WindowIcons {
    private static final String RESOURCE = "/icon.png";

    private static final Map<Integer, ByteBuffer> CACHE = new HashMap<Integer, ByteBuffer>();

    private WindowIcons() {
    }

    public static synchronized ByteBuffer rgba(int size) throws IOException {
        ByteBuffer cached = CACHE.get(size);
        if (cached == null) {
            byte[] pixels = render(size);
            ByteBuffer buffer = ByteBuffer.allocateDirect(pixels.length);
            buffer.put(pixels);
            buffer.flip();
            cached = buffer;
            CACHE.put(size, cached);
        }

        return cached.duplicate();
    }

    private static byte[] render(int size) throws IOException {
        BufferedImage image = scale(load(), size);
        int[] argb = image.getRGB(0, 0, size, size, null, 0, size);
        byte[] rgba = new byte[size * size * 4];
        for (int i = 0; i < argb.length; i++) {
            int pixel = argb[i];
            rgba[i * 4] = (byte) (pixel >>> 16);
            rgba[i * 4 + 1] = (byte) (pixel >>> 8);  
            rgba[i * 4 + 2] = (byte) pixel;       
            rgba[i * 4 + 3] = (byte) (pixel >>> 24); 
        }
        return rgba;
    }

    private static BufferedImage load() throws IOException {
        InputStream in = WindowIcons.class.getResourceAsStream(RESOURCE);
        if (in == null) {
            throw new IOException("Missing resource " + RESOURCE);
        }
        try {
            BufferedImage image = ImageIO.read(in);
            if (image == null) {
                throw new IOException("Unsupported image " + RESOURCE);
            }
            return image;
        } finally {
            in.close();
        }
    }

    private static BufferedImage scale(BufferedImage source, int size) {
        BufferedImage current = source;
        while (current.getWidth() / 2 >= size && current.getHeight() / 2 >= size) {
            current = resize(current, current.getWidth() / 2, current.getHeight() / 2);
        }
        if (current.getWidth() == size && current.getHeight() == size) {
            return current;
        }
        return resize(current, size, size);
    }

    private static BufferedImage resize(BufferedImage source, int width, int height) {
        BufferedImage target = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = target.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.drawImage(source, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        return target;
    }
}
