package at.andrew.squashtap;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Same-sport average per measured match; no line across missing or sparse records. */
final class PilotPulseTrend extends View {
    private final int[] values;
    private final int top,bottom;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    PilotPulseTrend(Context context,int[] values,String description){
        super(context);
        this.values=values.clone();
        int highest=0,lowest=401;
        for(int v:values)if(v>0){highest=Math.max(highest,v);lowest=Math.min(lowest,v);}
        top=highest;bottom=lowest;
        setContentDescription(description);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        float inset=getResources().getDisplayMetrics().density*5;
        float width=getWidth()-2*inset,height=getHeight()-2*inset;
        if(width<=0||height<=0||values.length<2||top<=0)return;
        float previousX=0,previousY=0;
        paint.setStrokeWidth(Math.max(2,inset*.4f));paint.setStrokeCap(Paint.Cap.ROUND);paint.setColor(0xff99dbce);
        for(int i=0;i<values.length;i++){
            int v=values[i];
            if(v<=0)continue;
            float x=inset+width*i/(values.length-1);
            float y=inset+(top==bottom?height/2:height*(top-v)/(top-bottom));
            if(i>0&&values[i-1]>0)canvas.drawLine(previousX,previousY,x,y,paint);
            canvas.drawCircle(x,y,inset*.48f,paint);
            previousX=x;previousY=y;
        }
    }
}
