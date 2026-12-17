package cn.lwf.interval;

import java.util.*;

class Routine {
    static class Stage {
        String name;
        boolean enabled=true, alternate;
        String first="左侧",second="右侧";
        int[] v;
        Stage(String name,int... v){this.name=name;this.v=v;}
        String fullName(){return alternate?first+second:name;}
        long seconds(){
            return v[0]+(long)v[4]*(v[3]*v[1]+(v[3]-1)*v[2])+(v[4]-1)*v[5];
        }
    }
    String name;
    String announcement(Position x,long seconds){
        String title=x.type==0 ? "准备，"+x.stage.fullName() : spoken(x);
        return title+"，"+seconds+"秒";
    }
    String spoken(Position x){
        return x.type==1?stageTitle(x):x.title();
    }
    String stageTitle(Position x){
        if(x.type==0)return x.stage.fullName();
        if(!x.stage.alternate)return x.stage.name;
        int before=x.rep-1;
        return (before&1)==0?x.stage.first:x.stage.second;
    }
    ArrayList<Stage> stages=new ArrayList<>();
    Routine(String name,Stage... data){this.name=name;Collections.addAll(stages,data);}
    static final String[] labels={"准备","锻炼","休息","组间休息","阶段间休息"};
    static class Position {
        Stage stage;
        int stageIndex,group,rep,type,duration;
        long end;
        Position(Stage s,int i,int g,int r,int k,long end){
            stage=s;stageIndex=i;group=g;rep=r;type=k;this.end=end;
            duration=s.v[new int[]{0,1,2,5,6}[k]];
        }
        String title(){return type==1?stage.name:labels[type];}
    }
    int last(){
        for(int i=stages.size()-1;i>=0;i--)if(stages.get(i).enabled)return i;
        return -1;
    }
    long total(){
        int last=last();long n=0;
        for(int i=0;i<=last;i++){
            Stage s=stages.get(i);
            if(s.enabled)n+=s.seconds()+(i<last?s.v[6]:0);
        }
        return n;
    }
    static int countdown(Position x,long second,int count){
        long left=x.end-second;
        return left>0 && left<=count && left<x.duration ? (int)left : 0;
    }
    Position at(long t){
        int last=last();long base=0;
        for(int i=0;i<=last;i++){
            Stage s=stages.get(i);if(!s.enabled)continue;
            int[] a=s.v;
            long end=base+s.seconds();
            if(t>=end){
                base=end+(i<last?a[6]:0);
                if(t<base)return new Position(s,i,a[4],a[3],4,base);
                continue;
            }
            base+=a[0];
            if(t<base)return new Position(s,i,1,1,0,base);
            long period=a[1]+a[2], work=a[3]*period-a[2], block=work+a[5];
            int g=(int)((t-base)/block);
            base+=g*block;
            if(t>=base+work)return new Position(s,i,g+1,a[3],3,base+block);
            int r=(int)((t-base)/period);
            base+=r*period;
            boolean active=t<base+a[1];
            return new Position(s,i,g+1,r+1,active?1:2,base+(active?a[1]:period));
        }
        return null;
    }
}
