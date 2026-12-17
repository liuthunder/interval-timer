package cn.lwf.interval;
class PlanTest {
    public static void main(String[] args){
        String[] moves={"A","B"};
        Plan p=new Plan(5,30,10,8,moves);
        assert p.total==315 && p.steps.size()==16;
        assert p.steps.get(15).name.equals("B");
        assert p.steps.get(15).round==8;
        assert new Plan(0,1,10,1,moves).total==1;
        assert new Plan(0,1,0,3,moves).steps.get(2).name.equals("A");
        Plan hold=new Plan(0,10,8,10,new String[]{"抱腿"},3,30);
        assert hold.total==576 && hold.steps.size()==59;
        assert hold.steps.get(19).name.equals("组间休息");
        assert hold.steps.get(20).group==2 && hold.steps.get(20).round==1;
        assert hold.steps.get(58).group==3 && hold.steps.get(58).round==10;
        System.out.println("Plan tests passed");
    }
}
