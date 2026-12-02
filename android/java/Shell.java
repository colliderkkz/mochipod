package org.mochipod.v3;

import android.app.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;


final class Shell extends FrameLayout {
    static final String[] names={"奶油白","樱花粉","薄荷绿","梦幻紫","经典银","午夜蓝"};
    static final int BACKDROP=0xff171817;
    // Body, rim, bezel, key, lettering, LCD glass and LCD ink.
    static final String[] finishes={
        "efe8da cabfaf d5cab7 d9cebb 615c52 b9c4a0 414c36",
        "f0cfd7 dba9b8 deb0bf e2b2c1 694d58 c8c9af 494d38",
        "c7e1d5 97c1ae a2c7b6 9fc5b2 455e53 b7c9a6 3e503c",
        "dcd0e8 b6a1cc bca9cd c3afd5 584e65 c3c3b1 454737",
        "d4d6dc abb0b7 b0b5bd b4b8bf 50565e bac4a5 414b38",
        "414e6b 7382a4 7686a5 7f8eab f2f0ee b0c1aa 38493c"
    };
    final int[] colors=new int[7];
    final Game game;
    final LCD lcd;
    IconPicker picker;
    final Button theme;
    final Key[] keys=new Key[3];
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    int selected;
    float unit,top,mid;

    boolean direct;

    Shell(Game game,boolean direct) {
        super(game);this.game=game;setWillNotDraw(false);setMotionEventSplittingEnabled(true);
        lcd=new LCD();addView(lcd);
        String[] labels={"A","B","C"};
        String[] descriptions={"A · 选择 / 游戏左键","B · 确认 / 游戏中键","C · 返回 / 游戏右键"};
        int[] codes={32,4,64};
        for(int i=0;i<keys.length;i++) {
            keys[i]=new Key(labels[i],descriptions[i],codes[i]);addView(keys[i]);
        }
        theme=new Button(game){
            final Paint swatch=new Paint(Paint.ANTI_ALIAS_FLAG);
            final int[] shades={0xffdbabb9,0xffa3c8b5,0xffb7a6cd};
            @Override protected void onDraw(Canvas canvas){
                float radius=getWidth()*.085f;
                float y=getHeight()/2f;
                for(int i=0;i<shades.length;i++){
                    swatch.setColor(shades[i]);
                    canvas.drawCircle(getWidth()/2f+(i-1)*radius*2.4f,y,radius,swatch);
                }
            }
        };
        theme.setStateListAnimator(null);
        theme.setContentDescription("选择外壳主题");theme.setPadding(0,0,0,0);
        theme.setOnClickListener(v->choose());addView(theme);
        setDirect(direct);
        apply(game.getPreferences(0).getInt("shell",0));
    }
    void setDirect(boolean enabled) {
        direct=enabled;cancelKeys();
        for(Key k:keys)k.setVisibility(enabled?GONE:VISIBLE);
        theme.setVisibility(enabled?GONE:VISIBLE);
        updateBars();requestLayout();invalidate();
    }
    private void updateBars() {
        int bg=direct?colors[5]:BACKDROP;
        game.getWindow().setStatusBarColor(bg);game.getWindow().setNavigationBarColor(bg);
        int flags=direct?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR:0;
        if(direct && android.os.Build.VERSION.SDK_INT>=26)flags|=View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        game.getWindow().getDecorView().setSystemUiVisibility(flags);
    }
    void apply(int index) {
        selected=Math.max(0,Math.min(5,index));
        String[] tokens=finishes[selected].split(" ");
        for(int i=0;i<colors.length;i++) colors[i]=Color.parseColor("#"+tokens[i]);
        for(Key k:keys) k.finish();
        theme.setBackgroundColor(Color.TRANSPARENT);
        updateBars();
        lcd.recolor();invalidate();
    }
    void choose() {
        cancelKeys();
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
            if(code==32)postDelayed(this,130);
        }};
        Key(String label,String desc,int value) {
            super(game);code=value;setText(label);setContentDescription(desc);setTextSize(15);
            setPadding(0,0,0,0);setMinWidth(0);setMinHeight(0);setStateListAnimator(null);
            setOnClickListener(v->{game.send(code);game.send(code|128);});
        }
        void finish(){
            StateListDrawable bg=new StateListDrawable();
            bg.addState(new int[]{android.R.attr.state_pressed},surface(colors[1],colors[3],1000));
            bg.addState(new int[]{},surface(colors[3],colors[2],1000));
            setBackground(bg);setTextColor(colors[4]);setElevation(getResources().getDisplayMetrics().density);
        }
        void cancel(){
            if(down)game.send(code|1024);
            owner=-1;
            down=false;removeCallbacks(repeat);setPressed(false);
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    lcd.cancel();
                    owner=e.getPointerId(0);down=true;setPressed(true);game.send(code);
                    postDelayed(repeat,500);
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
    void cancelKeys(){trackingSwipe=false;swiping=false;lcd.cancel();for(Key k:keys)k.cancel();}
    private float swipeX,swipeY;
    private int swipeFrame;
    private IconPicker swipePicker;
    private boolean trackingSwipe,swiping;

    // A deliberate right swipe also works on phones with a physical system Back key.
    // Cancel the original child before release, so the swipe never activates its tile.
    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        if(!direct)return super.dispatchTouchEvent(e);
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            swipeX=e.getX();swipeY=e.getY();swipeFrame=lcd.eventBase;swipePicker=picker;
            trackingSwipe=true;swiping=false;
        }
        if(action==MotionEvent.ACTION_CANCEL || action==MotionEvent.ACTION_POINTER_DOWN ||
                swipeFrame!=lcd.eventBase || swipePicker!=picker)trackingSwipe=false;
        float dx=e.getX()-swipeX,dy=Math.abs(e.getY()-swipeY);
        boolean across=dx>=Math.max(lcd.getWidth()*.22f,48*getResources().getDisplayMetrics().density)
                && dy<dx*.45f;
        if(trackingSwipe && !swiping && across &&
                (action==MotionEvent.ACTION_MOVE || action==MotionEvent.ACTION_UP)){
            MotionEvent cancel=MotionEvent.obtain(e);
            cancel.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();
            swiping=true;
        }
        if(swiping) {
            if(action==MotionEvent.ACTION_UP && trackingSwipe && across)game.onBackPressed();
        } else super.dispatchTouchEvent(e);
        if(action==MotionEvent.ACTION_UP || action==MotionEvent.ACTION_CANCEL){
            trackingSwipe=false;swiping=false;
        }
        return true;
    }
    final class LCD extends View {
        final Bitmap bitmap=Bitmap.createBitmap(320,240,Bitmap.Config.ARGB_8888);
        final int[] pixels=new int[320*240];
        byte[] last;
        final Paint pixelPaint=new Paint(0);
        LCD(){super(game);setLayerType(View.LAYER_TYPE_SOFTWARE,null);pixelPaint.setFilterBitmap(false);}
        int[] regions={};
        int eventBase,pressed=-1,owner=-1;
        void frame(byte[] bits,int[] next,int base){
            if(base!=eventBase || next.length!=regions.length) cancel();
            last=bits;regions=next;eventBase=base;recolor();
        }
        void cancel(){pressed=-1;owner=-1;invalidate();}
        int hit(float px,float py){
            float x=px*320/getWidth(),y=py*240/getHeight();
            for(int i=0;i<regions.length;i+=4)
                if(x>=regions[i] && x<regions[i+2] && y>=regions[i+1] && y<regions[i+3])return i;
            return -1;
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    for(Key k:keys)if(k.down)return false;
                    pressed=hit(e.getX(),e.getY());
                    if(pressed<0)return false;
                    owner=e.getPointerId(0);invalidate();break;
                case MotionEvent.ACTION_MOVE:
                    int i=e.findPointerIndex(owner);
                    if(i<0 || hit(e.getX(i),e.getY(i))!=pressed)cancel();
                    break;
                case MotionEvent.ACTION_UP:
                    if(owner==e.getPointerId(0) && pressed>=0 && hit(e.getX(),e.getY())==pressed)
                        game.send(eventBase+pressed/4);
                    cancel();break;
                case MotionEvent.ACTION_POINTER_DOWN: case MotionEvent.ACTION_CANCEL:cancel();break;
            }
            return true;
        }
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
            if(pressed>=0){
                c.save();c.scale(getWidth()/320f,getHeight()/240f);
                int x=regions[pressed]+2,y=regions[pressed+1]+2;
                int r=regions[pressed+2]-2,b=regions[pressed+3]-2;
                pixelPaint.setColor(colors[6]);
                c.drawRect(x,y,x+7,y+2,pixelPaint);c.drawRect(x,y,x+2,y+7,pixelPaint);
                c.drawRect(r-7,b-2,r,b,pixelPaint);c.drawRect(r-2,b-7,r,b,pixelPaint);
                c.restore();
            }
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
        if(direct){
            int scale=Math.min(getWidth()/4,getHeight()/3);
            centerView(lcd,scale*4,scale*3);
            if(picker!=null){
                int width=Math.min(getWidth(),Math.round(360*getResources().getDisplayMetrics().density));
                centerView(picker,width,Math.min(getHeight(),width*11/10));
            }
            return;
        }
        int target=Math.round(48*getResources().getDisplayMetrics().density);
        int corner=Math.min(target,Math.min(getWidth()/4,getHeight()/6));
        unit=Math.min(getWidth()/360f,(getHeight()-corner)/564f);
        mid=getWidth()/2f;top=Math.max(corner,(getHeight()-564*unit)/2);
        place(lcd,38,152,284,213);
        if(picker!=null)place(picker,18,52,324,359);
        for(int i=0;i<3;i++){
            keys[i].setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,12*unit);
            place(keys[i],66+i*86,428,56,56);
        }
        theme.measure(MeasureSpec.makeMeasureSpec(corner,MeasureSpec.EXACTLY),
                      MeasureSpec.makeMeasureSpec(corner,MeasureSpec.EXACTLY));
        theme.layout(getWidth()-corner,0,getWidth(),corner);
    }
    private void centerView(View v,int w,int h){
        int x=(getWidth()-w)/2,y=(getHeight()-h)/2;
        v.measure(MeasureSpec.makeMeasureSpec(w,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(h,MeasureSpec.EXACTLY));
        v.layout(x,y,x+w,y+h);
    }
    @Override protected void onDraw(Canvas c){
        if(direct){c.drawColor(colors[5]);return;}
        c.drawColor(BACKDROP);
        c.save();c.translate(mid-180*unit,top);c.scale(unit,unit);
        paint.setColor(colors[1]);c.drawRoundRect(10,10,350,554,79,79,paint);
        paint.setColor(colors[0]);c.drawRoundRect(14,14,346,550,75,75,paint);
        paint.setColor(colors[2]);c.drawRoundRect(28,111,332,400,20,20,paint);
        paint.setColor(colors[5]);c.drawRoundRect(38,126,322,390,9,9,paint);
        paint.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        paint.setTextSize(19);paint.setColor(colors[4]);
        String brand="MOCHIPOD";
        float tracking=3;
        float x=(360-paint.measureText(brand)-tracking*(brand.length()-1))/2;
        for(int i=0;i<brand.length();i++){
            c.drawText(brand,i,i+1,x,79,paint);
            x+=paint.measureText(brand,i,i+1)+tracking;
        }
        c.restore();
    }
}
