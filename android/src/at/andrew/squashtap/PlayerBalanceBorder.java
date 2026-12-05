package at.andrew.squashtap;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** Fixed foreground on the player profile; green shows the share of matches won. */
final class PlayerBalanceBorder extends Drawable {
    static final int WON=0xff93dfbc;
    static final int LOST=0xffff8ca4;

    private final boolean round;
    private final float inset, gap, winShare;
    private final Paint gutter=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF edge=new RectF();
    private final Path perimeter=new Path(), winSegment=new Path(), outside=new Path();
    private int alpha=255;

    PlayerBalanceBorder(boolean round,float inset,float width,int surface,int won,int lost){
        this.round=round;
        this.inset=inset+width/2;
        gap=width;
        winShare=(float)won/(won+lost);
        gutter.setColor(surface);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(width);
    }

    @Override protected void onBoundsChange(Rect bounds){
        edge.set(bounds);
        edge.inset(inset,inset);
        if(round){
            float radius=Math.min(edge.width(),edge.height())/2;
            edge.set(edge.centerX()-radius,edge.centerY()-radius,edge.centerX()+radius,edge.centerY()+radius);
        }
        RectF inside=new RectF(edge);
        inside.inset(gap,gap);
        outside.reset();
        outside.setFillType(Path.FillType.EVEN_ODD);
        outside.addRect(new RectF(bounds),Path.Direction.CW);
        if(round)outside.addOval(inside,Path.Direction.CW);
        else outside.addRect(inside,Path.Direction.CW);
        if(round)return;
        perimeter.reset();
        perimeter.moveTo(edge.centerX(),edge.top);
        perimeter.lineTo(edge.right,edge.top);
        perimeter.lineTo(edge.right,edge.bottom);
        perimeter.lineTo(edge.left,edge.bottom);
        perimeter.lineTo(edge.left,edge.top);
        perimeter.close();
        winSegment.reset();
        PathMeasure measure=new PathMeasure(perimeter,true);
        measure.getSegment(0,measure.getLength()*winShare,winSegment,true);
    }

    @Override public void draw(Canvas canvas){
        if(edge.isEmpty())return;
        gutter.setAlpha(alpha);
        canvas.drawPath(outside,gutter);
        stroke.setColor(winShare==1?WON:LOST);
        stroke.setAlpha(alpha);
        if(round)canvas.drawOval(edge,stroke);
        else canvas.drawPath(perimeter,stroke);
        if(winShare>0&&winShare<1){
            stroke.setColor(WON);
            stroke.setAlpha(alpha);
            if(round)canvas.drawArc(edge,-90,360*winShare,false,stroke);
            else canvas.drawPath(winSegment,stroke);
        }
    }

    @Override public void setAlpha(int alpha){this.alpha=alpha;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter filter){stroke.setColorFilter(filter);gutter.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
