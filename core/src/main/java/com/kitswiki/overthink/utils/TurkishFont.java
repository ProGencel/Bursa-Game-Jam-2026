package com.kitswiki.overthink.utils;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

import java.awt.Color;
import java.awt.Font;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

public final class TurkishFont {

    private TurkishFont() {}

    public static BitmapFont create() {
        // The bundled LibGDX font is missing Ğ, İ, Ş, ğ, ı and ş.
        // Rasterize the desktop logical font in memory so there is no font file to ship.
        Font font = new Font(Font.SANS_SERIF, Font.PLAIN, 16);
        int cell = 24;
        int columns = 16;
        StringBuilder characters = new StringBuilder();
        for(char c = ' '; c <= '~'; c++) characters.append(c);
        characters.append("ÇĞİÖŞÜçğıöşü");
        int rows = (characters.length() + columns - 1) / columns;
        BufferedImage image = new BufferedImage(columns * cell, rows * cell, BufferedImage.TYPE_INT_ARGB);
        var graphics = image.createGraphics();
        var data = new BitmapFont.BitmapFontData();
        try {
            graphics.setFont(font);
            graphics.setColor(Color.WHITE);
            graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            var metrics = graphics.getFontMetrics();
            var context = graphics.getFontRenderContext();
            data.capHeight = font.createGlyphVector(context, "H").getPixelBounds(context, 0, 0).height;
            data.xHeight = font.createGlyphVector(context, "x").getPixelBounds(context, 0, 0).height;
            data.setLineHeight(metrics.getHeight());
            data.ascent = metrics.getAscent() - data.capHeight;
            data.descent = -metrics.getDescent();
            data.spaceXadvance = metrics.charWidth(' ');

            for(int index = 0; index < characters.length(); index++)
            {
                char c = characters.charAt(index);
                var vector = font.createGlyphVector(context, new char[] {c});
                var bounds = vector.getPixelBounds(context, 0, 0);
                var glyph = new BitmapFont.Glyph();
                glyph.id = c;
                glyph.srcX = index % columns * cell + 1;
                glyph.srcY = index / columns * cell + 1;
                glyph.width = bounds.width;
                glyph.height = bounds.height;
                glyph.xoffset = bounds.x;
                glyph.yoffset = -(metrics.getAscent() + bounds.y + bounds.height);
                glyph.xadvance = metrics.charWidth(c);
                data.setGlyph(c, glyph);
                if(c == '?') data.missingGlyph = glyph;
                graphics.drawGlyphVector(vector, glyph.srcX - bounds.x, glyph.srcY - bounds.y);
            }
        } finally {
            graphics.dispose();
        }

        Pixmap pixels = new Pixmap(image.getWidth(), image.getHeight(), Pixmap.Format.RGBA8888);
        pixels.setBlending(Pixmap.Blending.None);
        for(int y = 0; y < image.getHeight(); y++)
            for(int x = 0; x < image.getWidth(); x++)
                pixels.drawPixel(x, y, 0xffffff00 | image.getRGB(x, y) >>> 24);
        Texture texture = new Texture(pixels);
        pixels.dispose();
        BitmapFont result = new BitmapFont(data, new TextureRegion(texture), true);
        result.setOwnsTexture(true);
        return result;
    }
}
