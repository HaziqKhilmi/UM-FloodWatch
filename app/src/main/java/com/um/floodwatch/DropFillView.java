package com.um.floodwatch;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/** Splash: an empty drop that fills with water, revealing the logo. */
public class DropFillView extends View {

    private final Bitmap logo;
    private final Paint full = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Path water = new Path();
    private final ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);

    public DropFillView(Context context, AttributeSet attrs) {
        super(context, attrs);
        logo = BitmapFactory.decodeResource(getResources(), R.drawable.logo_drop);
        animator.setStartDelay(300); // start with a blank screen
        animator.setDuration(1500);
        animator.addUpdateListener(a -> invalidate());
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        animator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        animator.cancel();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float scale = Math.min((float) getWidth() / logo.getWidth(),
                (float) getHeight() / logo.getHeight());
        float width = logo.getWidth() * scale;
        float height = logo.getHeight() * scale;
        float left = (getWidth() - width) / 2;
        float top = (getHeight() - height) / 2;
        RectF area = new RectF(left, top, left + width, top + height);
        float progress = animator.getAnimatedFraction(); // 0 during the start delay, never null
        if (progress <= 0) return;
        full.setAlpha((int) (255 * Math.min(1f, progress / 0.35f)));
        float wave = height * 0.04f * (1 - progress); // settles when full
        float level = area.bottom - height * progress;
        water.reset();
        water.moveTo(area.left, area.bottom);
        for (int i = 0; i <= 40; i++) {
            float y = level + wave * (float) Math.sin(i / 40f * 4 * Math.PI + progress * 12);
            water.lineTo(area.left + width * i / 40, progress >= 1 ? area.top : y);
        }
        water.lineTo(area.right, area.bottom);
        water.close();
        canvas.save();
        canvas.clipPath(water);
        canvas.drawBitmap(logo, null, area, full);
        canvas.restore();
    }
}
