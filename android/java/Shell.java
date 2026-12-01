package org.mochipod.v3;

import android.app.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import java.util.*;

final class Shell extends FrameLayout {
    static final String[] names={"奶油白","樱花粉","薄荷绿","梦幻紫","经典银","午夜蓝"};
    // Case highlight, base, bezel, key, lettering, LCD glass, LCD ink, accent.
    static final String[] finishes={
        "fff9e9 e5d8bc 857c67 fbf2de 514a3c ccd3ae 303c2e b27d47",
        "fff1ec e4afba 9c717d f9dce2 654651 d5cdb5 423638 bc657e",
        "e6f7e9 a8d1c2 64887d def1dd 365b50 c4d7b6 253f34 528b78",
        "f5f0ff c6b5df 877498 eadefa 574666 d1cfbd 3b3444 936fb0",
        "f7f8f7 bdc1c4 747a7a e7e9e8 43494a cdd3c1 303937 77868a",
        "394862 192639 0f192a 475973 ecdfc8 c1cabe 273444 c49d62"
    };
    final int[] colors=new int[8];
    final Game game;
    final LCD lcd;
    final Button theme;
    final Key[] keys=new Key[7];
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    int selected;
    float unit,top,mid;

    Shell(Game game) {
        super(game);this.game=game;setWillNotDraw(false);setMotionEventSplittingEnabled(true);
        lcd=new LCD();addView(lcd);
        String[] labels={"▲","▼","◀","▶","●","MENU","PLAY"};
        String[] descriptions={"上一项","下一项","左 / A","右 / C","确认 / B","返回 / 长按退出","状态"};
        int[] codes={2,1,32,64,4,8,16};
        for(int i=0;i<7;i++) {
            keys[i]=new Key(labels[i],descriptions[i],codes[i]);addView(keys[i]);
        }
        theme=new Button(game);theme.setText("外壳");theme.setTextSize(13);
        theme.setContentDescription("选择外壳主题");theme.setPadding(0,0,0,0);
        theme.setOnClickListener(v->choose());addView(theme);
        apply(game.getPreferences(0).getInt("shell",0));
    }
    void apply(int index) {
        selected=Math.max(0,Math.min(5,index));
        String[] tokens=finishes[selected].split(" ");
        for(int i=0;i<8;i++) colors[i]=Color.parseColor("#"+tokens[i]);
        for(Key k:keys) k.finish();
        theme.setBackgroundColor(Color.TRANSPARENT);theme.setTextColor(colors[4]);
        game.getWindow().setStatusBarColor(colors[0]);game.getWindow().setNavigationBarColor(colors[1]);
        game.getWindow().getDecorView().setSystemUiVisibility(selected==5?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        lcd.recolor();invalidate();
    }
    void choose() {
        int old=selected;
        AlertDialog d=new AlertDialog.Builder(game).setTitle("外壳")
            .setSingleChoiceItems(names,old,(dialog,i)->apply(i))
            .setPositiveButton("使用",(dialog,w)->game.getPreferences(0).edit().putInt("shell",selected).apply())
            .setNegativeButton("取消",(dialog,w)->apply(old)).create();
        d.setOnCancelListener(dialog->apply(old));d.show();
        d.getWindow().setGravity(Gravity.BOTTOM);
        d.getWindow().setDimAmount(.12f);
    }
    GradientDrawable surface(int first,int last,float radius) {
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{first,last});
        g.setCornerRadius(radius);g.setStroke(Math.max(1,(int)(unit*.8)),colors[2]);return g;
    }
    final class Key extends Button {
        final int code;
        boolean down;
        int owner=-1;
        final Runnable repeat=new Runnable(){public void run(){
            if(!down)return;game.send(code|256);
            if(code<=2)postDelayed(this,130);
        }};
        Key(String label,String desc,int value) {
            super(game);code=value;setText(label);setContentDescription(desc);setTextSize(15);
            setPadding(0,0,0,0);setMinWidth(0);setMinHeight(0);setStateListAnimator(null);
            setOnClickListener(v->{game.send(code);game.send(code|128);});
        }
        void finish(){
            StateListDrawable bg=new StateListDrawable();
            bg.addState(new int[]{android.R.attr.state_pressed},surface(colors[2],colors[3],1000));
            bg.addState(new int[]{},surface(colors[3],colors[1],1000));
            setBackground(bg);setTextColor(colors[4]);setElevation(2*getResources().getDisplayMetrics().density);
        }
        void cancel(){
            // MENU and PLAY fire on release. A canceled press has no release action.
            if(down && code!=8 && code!=16)game.send(code|128);
            owner=-1;
            down=false;removeCallbacks(repeat);setPressed(false);
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    owner=e.getPointerId(0);down=true;setPressed(true);game.send(code);
                    if(code<=2 || code==8 || code==16)postDelayed(repeat,500);
                    break;
                case MotionEvent.ACTION_MOVE:
                    int p=e.findPointerIndex(owner);
                    if(p<0 || e.getX(p)<0 || e.getY(p)<0 || e.getX(p)>=getWidth() || e.getY(p)>=getHeight())cancel();
                    break;
                case MotionEvent.ACTION_POINTER_UP:
                case MotionEvent.ACTION_UP:
                    if(e.getPointerId(e.getActionIndex())!=owner)break;
                    owner=-1;
                    if(down)game.send(code|128);
                    down=false;setPressed(false);removeCallbacks(repeat);break;
                case MotionEvent.ACTION_CANCEL:cancel();break;
            }
            return true;
        }
    }
    void cancelKeys(){for(Key k:keys)k.cancel();}
    final class LCD extends View {
        final Bitmap bitmap=Bitmap.createBitmap(320,240,Bitmap.Config.ARGB_8888);
        final int[] pixels=new int[320*240];
        byte[] last;
        final Paint pixelPaint=new Paint(0);
        LCD(){super(game);setLayerType(View.LAYER_TYPE_SOFTWARE,null);pixelPaint.setFilterBitmap(false);}
        void frame(byte[] bits){last=bits;recolor();}
        void recolor(){
            if(last!=null){
                for(int y=0;y<240;y++)for(int x=0;x<320;x++)
                    pixels[320*y+x]=colors[5+((last[(y/8)*320+x]>>(y%8))&1)];
                bitmap.setPixels(pixels,0,320,0,0,320,240);
            }
            invalidate();
        }
        @Override protected void onDraw(Canvas c){
            c.drawColor(colors[5]);
            if(last!=null)c.drawBitmap(bitmap,null,new Rect(0,0,getWidth(),getHeight()),pixelPaint);
        }
    }
    // Coordinates in a 360 by 564 design area; fit both safe dimensions.
    void place(View v,float x,float y,float w,float h){
        int l=Math.round(mid+(x-180)*unit),t=Math.round(top+y*unit);
        int width=Math.round(w*unit),height=Math.round(h*unit);
        if(v==lcd){width=4*Math.round(w*unit/4);height=width*3/4;}
        v.measure(MeasureSpec.makeMeasureSpec(width,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(height,MeasureSpec.EXACTLY));
        v.layout(l,t,l+width,t+height);
    }
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
        unit=Math.min(getWidth()/360f,getHeight()/564f);
        mid=getWidth()/2f;top=(getHeight()-564*unit)/2;
        place(lcd,20,75,320,240);place(theme,292,5,52,48);
        place(keys[0],153,337,54,49);place(keys[1],153,470,54,49);
        place(keys[2],79,401,54,54);place(keys[3],227,401,54,54);place(keys[4],148,396,64,64);
        place(keys[5],22,492,74,48);place(keys[6],264,492,74,48);
    }
    @Override protected void onDraw(Canvas c){
        paint.setShader(new LinearGradient(0,0,getWidth(),getHeight(),colors[0],colors[1],Shader.TileMode.CLAMP));
        c.drawRect(0,0,getWidth(),getHeight(),paint);paint.setShader(null);
        c.save();c.translate(mid-180*unit,top);c.scale(unit,unit);
        paint.setColor(colors[4]);paint.setTypeface(Typeface.create("sans-serif-rounded",Typeface.BOLD));
        paint.setTextSize(27);c.drawText("MochiPod",21,43,paint);
        paint.setColor(colors[7]);c.drawCircle(154,34,3,paint);
        paint.setColor(colors[2]);c.drawRoundRect(10,63,350,326,14,14,paint);
        paint.setColor(colors[6]);c.drawRoundRect(16,71,344,319,5,5,paint);
        paint.setColor(colors[2]);paint.setAlpha(46);c.drawCircle(180,428,94,paint);paint.setAlpha(255);
        paint.setColor(colors[2]);for(int i=0;i<5;i++)c.drawRoundRect(157+i*10,542,161+i*10,549,2,2,paint);
        c.restore();
    }
}
