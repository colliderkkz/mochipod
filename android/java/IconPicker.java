package org.mochipod.v3;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

final class IconPicker extends LinearLayout {
    private final Game game;
    private final LinearLayout[] cards=new LinearLayout[AppIcons.keys.length];
    private final TextView[] labels=new TextView[cards.length];
    private int focus;
    private boolean busy;
    private final int ink=0xff40382f;
    private int dp(float value){return Math.round(value*getResources().getDisplayMetrics().density);}

    IconPicker(Game game) {
        super(game);this.game=game;
        focus=game.icons.selected();
        setOrientation(VERTICAL);setPadding(dp(8),dp(5),dp(8),dp(6));setClickable(true);
        setBackgroundColor(0xfffaf4e9);
        TextView title=new TextView(game);
        title.setText("App Icon");title.setTextColor(ink);title.setGravity(Gravity.CENTER);
        title.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);title.setTextSize(17);
        addView(title,new LayoutParams(-1,-2));
        for(int row=0;row<3;row++){
            LinearLayout line=new LinearLayout(game);
            addView(line,new LayoutParams(-1,0,1));
            for(int col=0;col<3;col++){
                final int index=row*3+col;
                LinearLayout card=new LinearLayout(game);cards[index]=card;
                card.setPadding(dp(3),dp(3),dp(3),dp(2));card.setGravity(Gravity.CENTER);
                card.setOrientation(VERTICAL);card.setFocusable(true);
                LayoutParams slot=new LayoutParams(0,-1,1);
                slot.setMargins(dp(2),dp(2),dp(2),dp(2));line.addView(card,slot);
                int id=getResources().getIdentifier("pixel_"+AppIcons.keys[index],"drawable",game.getPackageName());
                Bitmap bitmap=BitmapFactory.decodeResource(getResources(),id);
                BitmapDrawable art=new BitmapDrawable(getResources(),bitmap);art.setFilterBitmap(false);
                ImageView image=new ImageView(game);
                image.setImageDrawable(art);image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                card.addView(image,new LayoutParams(-1,0,1));
                TextView label=new TextView(game);labels[index]=label;
                label.setGravity(Gravity.CENTER);label.setTextColor(ink);label.setSingleLine();
                label.setTextSize(12);card.addView(label,new LayoutParams(-1,-2));
                if(game.getPreferences(0).getBoolean("directTouch",true))
                    card.setOnClickListener(v->choose(index));
            }
        }
        refresh();
    }
    private void refresh(){
        int active=game.icons.selected();
        for(int i=0;i<cards.length;i++){
            GradientDrawable bg=new GradientDrawable();
            bg.setColor(i==active?0xffece4d5:Color.TRANSPARENT);
            if(i==focus) bg.setStroke(dp(2),ink);
            cards[i].setBackground(bg);
            labels[i].setText((i==active?"✓ ":"")+AppIcons.names[i]);
            cards[i].setSelected(i==active);
            cards[i].setContentDescription(AppIcons.names[i]+(i==active?"，当前图标":""));
        }
    }
    private void choose(int index){
        if(busy)return;
        focus=index;refresh();
        if(index!=game.icons.selected()){
            busy=true;game.requestIcon(index);
        }
    }
    void applied(){
        busy=false;refresh();
    }
    // Consume the complete key gesture so no release reaches the game menu.
    void key(int event){
        if(busy)return;
        if(event==32 || event==(32|256)){focus=(focus+1)%cards.length;refresh();}
        if(event==(4|128))choose(focus);
        if(event==(64|128) || event==(8|128))game.closeIcons();
    }
}
