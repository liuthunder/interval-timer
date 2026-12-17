package cn.lwf.interval;
import cn.lwf.interval.Routine.Stage;
class PlanTest {
    public static void main(String[] args){
        Stage a=new Stage("A",0,10,8,10,3,30,5);
        Routine p=new Routine("test",a);
        assert p.total()==576 && p.at(576)==null;
        assert p.at(10).type==2 && p.at(172).type==3;
        assert p.at(202).group==2 && p.at(575).rep==10;
        assert Routine.countdown(p.at(0),0,10)==0;
        assert Routine.countdown(p.at(7),7,3)==3;
        assert Routine.countdown(p.at(8),8,3)==2;
        assert Routine.countdown(p.at(9),9,3)==1;
        assert Routine.countdown(p.at(9),9,0)==0;
        assert Routine.countdown(p.at(17),17,1)==1;
        Stage b=new Stage("B",2,1,0,3,2,0,3);
        p.stages.add(b);
        assert p.total()==589 && p.at(576).type==4 && p.at(581).type==0;
        for(int t=0;t<p.total();t++){
            Routine.Position x=p.at(t);
            assert x.end>t && x.end-t<=x.duration;
        }
        b.enabled=false;assert p.total()==576;
        a.enabled=false;assert p.total()==0 && p.at(0)==null;
        Routine alt=new Routine("alt",new Stage("hold",0,10,5,5,1,0,0));
        Stage hold=alt.stages.get(0);hold.alternate=true;hold.first="L";hold.second="R";
        assert alt.total()==70;
        String order="";
        for(long t=0;t<alt.total();){
            Routine.Position pos=alt.at(t);
            if(pos.type==1)order+=alt.spoken(pos);else assert alt.spoken(pos).equals(pos.title());
            t=pos.end;
        }
        assert order.equals("LRLRL");
        alt.stages.add(new Stage("side",0,10,0,1,2,0,0));
        assert alt.spoken(alt.at(70)).equals("side");
        Stage side=alt.stages.get(1);
        side.alternate=true;side.first="A";side.second="B";
        assert alt.spoken(alt.at(70)).equals("A") && alt.spoken(alt.at(80)).equals("B");
        hold.alternate=false;assert alt.spoken(alt.at(0)).equals("hold");
        System.out.println("Routine tests passed");
    }
}
