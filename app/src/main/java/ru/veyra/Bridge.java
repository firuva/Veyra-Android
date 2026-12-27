package ru.veyra;
import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.os.*;

public final class Bridge extends Service {
    static volatile Bridge current;
    static volatile boolean ready;
    private String previous="";
    private final Handler h=new Handler(Looper.getMainLooper());
    private int attempt;
    private String addr;
    private boolean active;
    private final Runnable timeout=()->lost();
    private final Runnable retry=()->dial();
    public IBinder onBind(Intent i){return null;}
    public void onCreate(){
        super.onCreate();
        current=this;
        getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel("link","Связь с часами",NotificationManager.IMPORTANCE_LOW));
    }
    static void update(){
        Bridge s=current;
        if(s!=null)s.h.post(()->{if(s.active)s.notifyState();});
    }
    private void notifyState(){
        String text=Main.status;
        if(ready&&!"—".equals(Main.battery))text+=" · "+Main.battery+"%";
        String fingerprint=text+"|"+ready+"|"+(Main.link!=null);
        if(previous.equals(fingerprint))return;
        previous=fingerprint;
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Main.class)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b=new Notification.Builder(this,"link").setContentTitle("Veyra")
            .setSmallIcon(android.R.drawable.ic_popup_sync).setContentText(text)
            .setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true);
        String action=ready||Main.link!=null?"stop":"retry";
        PendingIntent pi=PendingIntent.getService(this,1,new Intent(this,Bridge.class).setAction(action),PendingIntent.FLAG_IMMUTABLE);
        b.addAction(0,action.equals("stop")?"Отключить":"Переподключить",pi);
        if(action.equals("retry"))b.addAction(0,"Остановить",PendingIntent.getService(this,2,new Intent(this,Bridge.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE));
        startForeground(138,b.build());
    }
    public int onStartCommand(Intent i,int flags,int id){
        if(i==null||"stop".equals(i.getAction())){end();return START_NOT_STICKY;}
        if(i.hasExtra("address"))addr=i.getStringExtra("address");
        if(!BluetoothAdapter.checkBluetoothAddress(addr)){end();return START_NOT_STICKY;}
        active=true;attempt=0;previous="";
        try{notifyState();dial();}catch(SecurityException e){end();}
        return START_NOT_STICKY;
    }
    private void closeLink(){
        if(Channels.current!=null){
            Main.report+="\n"+Channels.current.summary(true);
            Channels.current.h.removeCallbacksAndMessages(null);
            Channels.current=null;
        }
        ready=false;h.removeCallbacks(timeout);h.removeCallbacks(retry);
        BluetoothGatt old=Main.link;Main.link=null;
        if(old!=null)try{old.close();}catch(SecurityException ignored){}
        Main.clearData();
    }
    private void dial(){
        if(!active)return;
        closeLink();
        try{
            BluetoothAdapter a=BluetoothAdapter.getDefaultAdapter();
            if(a==null||!a.isEnabled()){Main.status="Bluetooth выключен";Main.refresh();return;}
            Main.watch=a.getRemoteDevice(addr);
            Main.status="Подключение…";
            Main.link=Main.watch.connectGatt(this,false,new Link(),BluetoothDevice.TRANSPORT_LE,BluetoothDevice.PHY_LE_1M_MASK,h);
            if(Main.link==null){lost();return;}
            h.postDelayed(timeout,20000);Main.refresh();
        }catch(SecurityException e){Main.status="Нужен доступ к Bluetooth";Main.refresh();}
    }
    void connected(){
        h.removeCallbacks(timeout);ready=true;attempt=0;
    }
    void lost(){
        closeLink();
        if(!active)return;
        if(attempt<5){
            int sec=2<<attempt++;
            Main.status="Связь потеряна · повтор через "+sec+" с";
            h.postDelayed(retry,sec*1000L);
        }else Main.status="Часы не подключены";
        Main.refresh();
    }
    void end(){
        active=false;closeLink();Main.status="Часы не подключены";Main.refresh();
        stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();
    }
    public void onDestroy(){
        if(current==this){current=null;active=false;closeLink();}
        super.onDestroy();
    }
}
