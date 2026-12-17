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
        System.out.println("Plan tests passed");
    }
}
