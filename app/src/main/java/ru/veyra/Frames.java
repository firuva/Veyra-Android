package ru.veyra;

// Streaming, bounded frame reader. Never persist the payload or device identifiers.
final class Frames {
    private final byte[] buf=new byte[1030];
    private int used;
    int valid,bad;
    long last;
    static int crc(byte[] p,int offset,int size){
        int v=0;
        for(int i=offset;i<offset+size;i++){
            v^=p[i]&255;
            for(int k=0;k<8;k++) v=(v&1)==0?v>>>1:(v>>>1)^0xa001;
        }
        return v;
    }
    static byte[] powerRequest(){
        byte[] p={(byte)0xab,1,0,3,0,0,2,3,16};
        int c=crc(p,6,3);p[4]=(byte)(c>>8);p[5]=(byte)c;return p;
    }
    int feed(byte[] data,long now){
        if(now-last>2500)used=0;
        last=now;
        int power=-1;
        for(byte value:data){
            if(used==0&&(value&255)!=171)continue;
            buf[used++]=value;
            if(used<6)continue;
            int size=((buf[2]&255)<<8)|(buf[3]&255);
            if(size>1024||size<3){bad++;used=0;continue;}
            if(used<size+6)continue;
            if(crc(buf,6,size)==(((buf[4]&255)<<8)|(buf[5]&255))){
                valid++;
                if(buf[1]==17&&size==4&&buf[6]==2&&buf[7]==3&&(buf[9]&255)<=100)power=buf[9]&255;
            }else bad++;
            used=0;
        }
        return power;
    }
}
