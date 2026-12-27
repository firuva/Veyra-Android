package ru.veyra;
import android.widget.*;
import android.view.*;
import android.graphics.Typeface;
final class Render implements Runnable {
    private static int dp(int d){ return Math.round(d*Main.screen.getResources().getDisplayMetrics().density); }
    static TextView card(LinearLayout row,String tag,int colour,boolean compact){
        TextView v=new TextView(Main.screen);
        v.setTag(tag);v.setTextColor(colour);v.setTextSize(compact?16:15);
        v.setTypeface(Typeface.create("sans-serif-medium",0));
        v.setPadding(dp(15),dp(14),dp(15),dp(14));
        v.setLineSpacing(dp(4),1f);
        Main.surface(v,0xff191c23);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(compact?0:-1,-2,compact?1:0);
        lp.topMargin=dp(10);
        if(tag.equals("charge"))lp.rightMargin=dp(8);
        row.addView(v,lp);return v;
    }
    static void setup(LinearLayout layout){
        LinearLayout row=new LinearLayout(Main.screen);
        layout.addView(row,-1,-2);
        card(row,"charge",0xff9ee6bf,true);
        card(row,"pulse",0xffffa282,true);
        card(layout,"details",0xffd1d7e3,false);
        card(layout,"profile",0xffb6c8f0,false);
    }
    private void set(String tag,String text){
        TextView v=Main.root.findViewWithTag(tag);
        if(!text.contentEquals(v.getText()))v.setText(text);
    }
    public void run(){
        if(Main.summary==null)return;
        String name="Мои часы";
        if(Main.link!=null && Main.watch!=null){
            try{String n=Main.watch.getName();if(n!=null&&!n.isEmpty())name=n;}catch(SecurityException ignored){}
        }
        Main.summary.setText(name+"\n"+Main.status);
        set("charge","Заряд\n"+Main.battery+("—".equals(Main.battery)?"":" %"));
        set("pulse","Пульс\n"+Main.heart+("—".equals(Main.heart)?"":" уд/мин"));
        set("details","Модель   "+Main.model+"\nПрошивка   "+Main.firmware);
        Channels a=Channels.current;
        set("profile",a==null?"Профиль Bluetooth\n"+Main.profile:a.summary(false));
        Main.root.findViewWithTag("power").setVisibility(a!=null&&a.canAsk()?View.VISIBLE:View.GONE);
        Main.root.findViewWithTag("again").setVisibility(Main.link==null?View.VISIBLE:View.GONE);
    }
}
