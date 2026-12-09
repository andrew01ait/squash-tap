package at.andrew.squashtap;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Read-only 0–100% rail. A missing sample has neither fill nor marker. */
final class QuickStatBar extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rail=new RectF();
    private final Path clip=new Path();
    private final float density;
    final double share;

    QuickStatBar(Context context,long won,long lost){
        super(context);
        density=getResources().getDisplayMetrics().density;
        share=won==0&&lost==0?Double.NaN:won/((double)won+lost);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        float radius=3*density, cy=getHeight()/2f, left=radius, right=getWidth()-radius;
        if(right<=left)return;
        rail.set(left,cy-radius,right,cy+radius);
        paint.setColor(0xff505861);
        canvas.drawRoundRect(rail,radius,radius,paint);
        if(Double.isNaN(share))return;
        float split=left+(float)share*(right-left);
        clip.reset();
        clip.addRoundRect(rail,radius,radius,Path.Direction.CW);
        int save=canvas.save();
        canvas.clipPath(clip);
        paint.setColor(PlayerBalanceBorder.LOST);
        canvas.drawRect(split,rail.top,right,rail.bottom,paint);
        paint.setColor(PlayerBalanceBorder.WON);
        canvas.drawRect(left,rail.top,split,rail.bottom,paint);
        float middle=rail.centerX();
        paint.setColor(0xff202020);
        canvas.drawRect(middle-density/2,rail.top,middle+density/2,rail.bottom,paint);
        canvas.restoreToCount(save);
        paint.setColor(0xff202020);
        canvas.drawCircle(split,cy,4.2f*density,paint);
        paint.setColor(0xfff2f6fc);
        canvas.drawCircle(split,cy,2.8f*density,paint);
    }
}
