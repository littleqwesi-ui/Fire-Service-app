package com.fireservice.service;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Reads, shrinks and saves incident photos. Photos are always stored as JPEG, at most 1600 pixels on the long side. */
public final class PhotoStore {
    public static final int MAX_SIDE = 1600;
    public static final int MAX_PHOTOS = 6;

    private PhotoStore() {}

    /** Reads an image file, or throws IOException if it is not a picture the program understands. */
    public static BufferedImage read(File file) throws IOException {
        BufferedImage img = ImageIO.read(file);
        if (img == null) throw new IOException(file.getName() + " is not a picture (use JPG, PNG, GIF or BMP).");
        return img;
    }

    /** Scales an image so its long side is at most {@code maxSide}, on a white background (JPEG has no transparency). */
    public static BufferedImage scaled(BufferedImage src, int maxSide) {
        double k = Math.min(1.0, (double) maxSide / Math.max(src.getWidth(), src.getHeight()));
        int w = Math.max(1, (int) Math.round(src.getWidth() * k));
        int h = Math.max(1, (int) Math.round(src.getHeight() * k));
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, w, h);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }

    /** Saves a copy of {@code source} into {@code dest} as a JPEG. */
    public static void saveAsJpeg(File source, Path dest) throws IOException {
        BufferedImage img = scaled(read(source), MAX_SIDE);
        Files.createDirectories(dest.getParent());
        if (!ImageIO.write(img, "jpg", dest.toFile())) throw new IOException("Could not save " + source.getName());
    }
}
