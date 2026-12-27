package ru.veyra;
import android.bluetooth.*;
import android.os.*;
import java.util.UUID;

final class Channels {
    static final UUID NUS=UUID.fromString("6e400001-b5a3-f393-e0a9-e50e24dcca9e"),
        TX=UUID.fromString("6e400003-b5a3-f393-e0a9-e50e24dcca9e"),
        RX=UUID.fromString("6e400002-b5a3-f393-e0a9-e50e24dcca9e"),
        AE=UUID.fromString("0000ae00-0000-1000-8000-00805f9b34fb"),
        AE2=UUID.fromString("0000ae02-0000-1000-8000-00805f9b34fb"),
        CCC=UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");
    static Channels current;
    final BluetoothGatt g;
    final Frames frames=new Frames();
    final Handler h=new Handler(Looper.getMainLooper());
    final long start=SystemClock.elapsedRealtime();
    final String[] state={"ожидание","ожидание"};
    final int[] packets=new int[2],bytes=new int[2];
    final long[] first={-1,-1},last={-1,-1};
    int index;
    boolean nusOk,waiting,used;
    BluetoothGattDescriptor pending;
    String result="Запрос не отправлен";
    Channels(BluetoothGatt g){this.g=g;}
    static boolean begin(BluetoothGatt g){
        if(g.getService(NUS)==null&&g.getService(AE)==null)return false;
        current=new Channels(g);current.next();return true;
    }
    boolean active(){return current==this&&g==Main.link;}
    void next(){
        if(!active())return;
        if(index==2){Main.status="Часы подключены";Main.refresh();return;}
        BluetoothGattService s=g.getService(index==0?NUS:AE);
        BluetoothGattCharacteristic c=s==null?null:s.getCharacteristic(index==0?TX:AE2);
        BluetoothGattDescriptor d=c==null?null:c.getDescriptor(CCC);
        if(d==null||(c.getProperties()&16)==0){state[index++]="нет подписки";next();return;}
        try{
            if(g.setCharacteristicNotification(c,true)&&d.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)&&g.writeDescriptor(d)){
                pending=d;state[index]="подписка…";Main.refresh();
                h.postDelayed(()->{if(active()&&pending==d){state[index]="таймаут";Main.refresh();}},6000);
                return;
            }
        }catch(SecurityException ignored){}
        state[index++]="отказ";next();
    }
    boolean descriptor(BluetoothGattDescriptor d,int code){
        if(!active()||d!=pending)return false;
        pending=null;
        if(index==0)nusOk=code==0;
        state[index++]=code==0?"активен":"ошибка "+code;next();return true;
    }
    boolean canAsk(){return active()&&index==2&&nusOk&&!used&&g.getService(NUS).getCharacteristic(RX)!=null;}
    void request(){
        if(!canAsk())return;
        BluetoothGattCharacteristic c=g.getService(NUS).getCharacteristic(RX);
        used=true;result="Запись недоступна";
        try{
            if((c.getProperties()&8)!=0){
                c.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
                c.setValue(Frames.powerRequest());
                if(g.writeCharacteristic(c)){
                    waiting=true;result="Ждём ответ…";
                    h.postDelayed(()->{if(active()&&waiting){waiting=false;result="Нет ответа за 8 с";Main.refresh();}},8000);
                }
            }
        }catch(SecurityException ignored){}
        Main.refresh();
    }
    void received(UUID id,byte[] data){
        if(!active()||data==null)return;
        int k=id.equals(TX)?0:id.equals(AE2)?1:-1;
        if(k<0)return;
        long now=SystemClock.elapsedRealtime();
        if(packets[k]++==0)first[k]=now-start;
        last[k]=now-start;bytes[k]+=data.length;
        if(k==0){
            int p=frames.feed(data,now);
            if(waiting&&p>=0){waiting=false;Main.battery=Integer.toString(p);result="Ответ POWER: "+p+" % · сверь с часами";}
        }
        if(!scheduled){scheduled=true;h.postDelayed(()->{scheduled=false;if(active())Main.refresh();},500);}
    }
    boolean scheduled;
    String summary(boolean export){
        StringBuilder b=new StringBuilder();
        for(int i=0;i<2;i++){
            b.append(i==0?"UART":"AE02").append(" · ").append(state[i]).append(" · ").append(packets[i]).append(" пак. / ").append(bytes[i]).append(" Б");
            if(export&&first[i]>=0)b.append(" · ").append(first[i]).append("…").append(last[i]).append(" мс");
            b.append("\n");
        }
        return b+"Кадры AB: "+frames.valid+" · "+result+(export?"\nОшибки формата/CRC: "+frames.bad:"");
    }
}
