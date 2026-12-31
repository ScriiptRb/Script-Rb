package net.kdt.pojavlaunch;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.net.Uri;
import android.util.AttributeSet;
import android.view.View;

import java.io.InputStream;

/** Front-facing paper-doll preview rendered from the player's actual 64x64 Minecraft skin. */
public class ImbaSkinPreviewView extends View {
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private Bitmap skin;
    private String accessory = "Нет";
    private Uri skinUri;

    public ImbaSkinPreviewView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        reload();
    }

    public void setSkinUri(Uri uri) {
        skinUri = uri;
        try {
            getContext().getContentResolver().takePersistableUriPermission(uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) { }
        reload();
        invalidate();
    }

    public void setAccessory(String value) {
        accessory = value == null ? "Нет" : value;
        invalidate();
    }

    public void reload() {
        String saved = getContext().getSharedPreferences("imba_cosmetics", Context.MODE_PRIVATE)
                .getString("skin_uri", null);
        if (skinUri == null && saved != null) {
            try { skinUri = Uri.parse(saved); } catch (Exception ignored) { }
        }
        skin = null;
        if (skinUri != null) {
            try (InputStream input = getContext().getContentResolver().openInputStream(skinUri)) {
                skin = BitmapFactory.decodeStream(input);
                if (skin != null && (skin.getWidth() < 64 || skin.getHeight() < 32)) skin = null;
            } catch (Exception ignored) { skin = null; }
        }
        accessory = getContext().getSharedPreferences("imba_cosmetics", Context.MODE_PRIVATE)
                .getString("accessory", "Нет");
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float scale = Math.min(getWidth() / 180f, getHeight() / 225f);
        canvas.save();
        canvas.translate((getWidth() - 180f * scale) / 2f, (getHeight() - 225f * scale) / 2f);
        canvas.scale(scale, scale);
        if (skin == null) drawSteve(canvas); else drawSkin(canvas);
        drawAccessory(canvas);
        canvas.restore();
    }

    private void drawSkin(Canvas c) {
        // Classic 64x64 Minecraft skin front faces, assembled into a full-body preview.
        drawPart(c, 8, 8, 8, 8, 62, 8, 56, 56);
        drawPart(c, 20, 20, 8, 12, 65, 72, 50, 76);
        drawPart(c, 44, 20, 4, 12, 40, 76, 25, 72);
        drawPart(c, 36, 52, 4, 12, 115, 76, 25, 72);
        drawPart(c, 4, 20, 4, 12, 65, 150, 25, 70);
        drawPart(c, 20, 52, 4, 12, 90, 150, 25, 70);
        // Outer hat layer on head, jacket layer on torso and sleeve overlays.
        if (skin.getWidth() >= 64 && skin.getHeight() >= 64) {
            drawPart(c, 40, 8, 8, 8, 58, 4, 64, 64);
            drawPart(c, 20, 36, 8, 12, 65, 72, 50, 76);
        }
    }

    private void drawPart(Canvas c, int sx, int sy, int sw, int sh, float dx, float dy, float dw, float dh) {
        if (sx + sw > skin.getWidth() || sy + sh > skin.getHeight()) return;
        c.drawBitmap(skin, new Rect(sx, sy, sx + sw, sy + sh),
                new RectF(dx, dy, dx + dw, dy + dh), paint);
    }

    private void drawSteve(Canvas c) {
        Paint p = new Paint();
        p.setColor(0xffc58a63); c.drawRect(62, 8, 118, 64, p);
        p.setColor(0xff68432f); c.drawRect(62, 8, 118, 19, p);
        p.setColor(0xff3d8ac2); c.drawRect(65, 72, 115, 148, p);
        p.setColor(0xffc58a63); c.drawRect(40, 76, 65, 148, p); c.drawRect(115, 76, 140, 148, p);
        p.setColor(0xff344b83); c.drawRect(65, 150, 90, 220, p); c.drawRect(90, 150, 115, 220, p);
        p.setColor(0xff30343b); c.drawRect(62, 212, 90, 224, p); c.drawRect(90, 212, 118, 224, p);
        p.setColor(0xff243b70); c.drawRect(74, 30, 86, 38, p); c.drawRect(96, 30, 108, 38, p);
    }

    private void drawAccessory(Canvas c) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        switch (accessory) {
            case "Корона":
                p.setColor(0xffffca42);
                PathHelper.drawCrown(c, p);
                break;
            case "Шапка":
                p.setColor(0xff2d9c68); c.drawRoundRect(58, 1, 122, 18, 5, 5, p);
                p.setColor(0xffd9f3dc); c.drawRect(58, 13, 122, 19, p);
                break;
            case "Очки":
                p.setColor(0xff17212b); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4);
                c.drawRect(66, 30, 88, 46, p); c.drawRect(92, 30, 114, 46, p);
                c.drawLine(88, 37, 92, 37, p); p.setStyle(Paint.Style.FILL);
                break;
            case "Крылья":
                p.setColor(0xff9ed9e8);
                c.drawRoundRect(6, 94, 39, 160, 12, 12, p);
                c.drawRoundRect(141, 94, 174, 160, 12, 12, p);
                p.setColor(0xffd8f4fa);
                for (int i=0;i<4;i++) { c.drawLine(12, 104+i*12, 34, 114+i*12, p); c.drawLine(146, 114+i*12, 168, 104+i*12, p); }
                break;
            case "Плащ":
                p.setColor(0xff8c3d56); c.drawRect(55, 74, 125, 151, p);
                p.setColor(0xffffd6a5); c.drawRect(82, 88, 98, 104, p);
                break;
            default: break;
        }
    }

    private static final class PathHelper {
        static void drawCrown(Canvas c, Paint p) {
            android.graphics.Path path = new android.graphics.Path();
            path.moveTo(58, 21); path.lineTo(58, 2); path.lineTo(75, 14);
            path.lineTo(90, 0); path.lineTo(105, 14); path.lineTo(122, 2);
            path.lineTo(122, 21); path.close(); c.drawPath(path, p);
            p.setColor(0xffffefb0); c.drawRect(58, 18, 122, 25, p);
        }
    }
}