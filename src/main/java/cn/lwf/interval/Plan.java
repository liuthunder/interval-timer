package cn.lwf.interval;

import java.util.*;

class Plan {
    static class Step {
        final String name;
        final int round, seconds; int group;
        Step(String n,int r,int s){ name=n; round=r; seconds=s; }
    }
    final List<Step> steps=new ArrayList<>();
    int total, group=1;
    void add(String n,int r,int s){
        if(s>0){steps.add(new Step(n,r,s)); steps.get(steps.size()-1).group=group; total+=s;}
    }
    Plan(int prep,int active,int rest,int rounds,String[] names){
        this(prep,active,rest,rounds,names,1,0);
    }
    Plan(int prep,int active,int rest,int rounds,String[] names,int groups,int gap){
        add("准备",1,prep);
        for(group=1;group<=groups;group++){
        for(int i=1;i<=rounds;i++){
            String name=names[(i-1)%names.length].trim();
            add(name.isEmpty()?"训练":name,i,active);
            if(i<rounds)add("休息",i,rest);
        }
        if(group<groups)add("组间休息",rounds,gap);
        }
    }
}
