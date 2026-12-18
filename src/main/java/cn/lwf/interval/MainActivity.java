package cn.lwf.interval;

import android.app.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.content.*;
import android.media.*;
import android.speech.tts.*;
import android.text.*;
import java.util.*;
import org.json.*;
import cn.lwf.interval.Routine.*;

public class MainActivity extends Activity {
    final int white=Color.WHITE, ink=0xff172532, gray=0xff697681, green=0xff06ba65,
        blue=0xff62b3fa, paper=0xfff5f6f7;
    SharedPreferences db;
    ArrayList<Routine> plans=new ArrayList<>();
    Routine plan,draft;
    LinearLayout root,body,nav;
    int tab=1,page=0,editing,selected;
    boolean sorting,running,started;
    long elapsed,since,total;
    Handler h=new Handler(Looper.getMainLooper());
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    void shape(View v,int color,int radius,int stroke){
        GradientDrawable b=new GradientDrawable();b.setColor(color);b.setCornerRadius(dp(radius));
        if(stroke!=0)b.setStroke(dp(1),stroke);v.setBackground(b);
    }
    LinearLayout line(LinearLayout p,boolean vertical,int height){
        LinearLayout r=new LinearLayout(this);r.setOrientation(vertical?1:0);
        r.setGravity(Gravity.CENTER_VERTICAL);p.addView(r,-1,height<0?height:dp(height));return r;
    }
    void weight(View v,float w){
        LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)v.getLayoutParams();
        if(((LinearLayout)v.getParent()).getOrientation()==0)lp.width=0;else lp.height=0;
        lp.weight=w;v.setLayoutParams(lp);
    }
    TextView txt(LinearLayout p,String s,int size,int color){
        TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);
        v.setGravity(Gravity.CENTER);v.setPadding(dp(5),dp(5),dp(5),dp(5));
        p.addView(v,p.getOrientation()==1?-1:-2,-2);return v;
    }
    TextView left(LinearLayout p,String s){
        TextView v=txt(p,s,16,ink);v.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);weight(v,1);return v;
    }
    TextView action(LinearLayout p,String s,int color,Runnable run){
        TextView v=txt(p,s,16,color);v.setMinHeight(dp(44));v.setOnClickListener(x->run.run());return v;
    }
    TextView pill(LinearLayout p,String s,Runnable run){
        TextView v=action(p,s,white,run);shape(v,green,28,0);v.setPadding(dp(16),0,dp(16),0);return v;
    }
    LinearLayout card(){
        LinearLayout c=line(body,true,-2);shape(c,white,14,0);c.setPadding(dp(12),dp(6),dp(12),dp(6));
        ((LinearLayout.LayoutParams)c.getLayoutParams()).bottomMargin=dp(12);return c;
    }
    void msg(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    void ask(String s,Runnable r){new AlertDialog.Builder(this).setMessage(s).setNegativeButton("取消",null)
        .setPositiveButton("确定",(a,b)->r.run()).show();}
    EditText input(LinearLayout p,String s){
        EditText e=new EditText(this);e.setSingleLine();e.setText(s);e.setTextColor(ink);
        e.setFilters(new InputFilter.LengthFilter[]{new InputFilter.LengthFilter(40)});
        e.setHint("请输入名称");p.addView(e,-1,dp(54));return e;
    }
    JSONArray encode(Routine r){
        JSONArray a=new JSONArray().put(r.name);
        for(Stage s:r.stages){
            JSONArray b=new JSONArray().put(s.fullName()).put(s.enabled);
            for(int n:s.v)b.put(n);
            a.put(b.put(s.alternate).put(s.first).put(s.second));
        }
        return a;
    }
    Routine decode(JSONArray a)throws JSONException{
        Routine r=new Routine(a.getString(0));
        int begin=1;
        if(a.opt(1) instanceof Boolean){
            begin=4; // v2.2 stored alternation on the plan
        }
        for(int j=begin;j<a.length();j++){
            JSONArray b=a.getJSONArray(j);int[] v=new int[7];
            for(int i=0;i<7;i++)v[i]=b.getInt(i+2);
            Stage s=new Stage(b.getString(0),v);s.enabled=b.getBoolean(1);
            if(b.length()>=12){
                s.alternate=b.getBoolean(9);s.first=b.getString(10);s.second=b.getString(11);
            }else if(begin==4){
                s.alternate=a.getBoolean(1);s.first=a.getString(2);s.second=a.getString(3);
            }
            r.stages.add(s);
        }
        return r;
    }
    void save(){
        JSONArray a=new JSONArray();for(Routine r:plans)a.put(encode(r));
        db.edit().putString("plans",a.toString()).putInt("selected",selected).apply();
    }
    Routine sample(String n){return new Routine(n,new Stage(n,0,10,8,10,3,30,0));}
    void load(){
        try{
            JSONArray a=new JSONArray(db.getString("plans","[]"));
            for(int i=0;i<a.length();i++)plans.add(decode(a.getJSONArray(i)));
        }catch(JSONException e){msg("本地计划读取失败");}
        if(plans.isEmpty()){
            // 默认配置：真机上的「平躺练腰」计划，首次安装即可直接开练
            plans.add(Defaults.flatBack());
            plans.add(new Routine("示例-单阶段",new Stage("训练",5,30,10,8,1,0,0)));
            plans.add(new Routine("示例-多阶段",new Stage("热身",5,20,0,1,1,0,10),
                new Stage("开合跳",0,30,10,4,2,30,0)));
            selected=0;
            if(db.contains("v0")){
                int[] v={5,30,10,8,1,30,0};
                for(int i=0;i<6;i++)v[i]=db.getInt("v"+i,v[i]);
                Routine old=new Routine("旧版设置");
                for(String n:db.getString("names","训练").split("[,，、]",-1))
                    old.stages.add(new Stage(n.trim().isEmpty()?"训练":n.trim(),v.clone()));
                plans.add(old);
            }
            save();
        }else selected=Math.max(0,Math.min(plans.size()-1,db.getInt("selected",0)));
        plan=plans.get(selected);
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);setVolumeControlStream(AudioManager.STREAM_MUSIC);db=getSharedPreferences("timer",0);load();
        root=new LinearLayout(this);root.setOrientation(1);setContentView(root);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        show(1);
    }
    void screen(String title,int level){
        page=level;root.setPadding(0,0,0,0);root.removeAllViews();root.setBackgroundColor(paper);
        getWindow().setStatusBarColor(ink);getWindow().setNavigationBarColor(ink);
        LinearLayout top=line(root,false,50);top.setBackgroundColor(white);
        if(level>0)action(top,"  ‹ 返回",ink,()->onBackPressed());
        TextView t=txt(top,title,18,ink);t.setTypeface(Typeface.DEFAULT_BOLD);weight(t,1);
        if(level>0)txt(top,"　　　　",16,ink);
        ScrollView scroll=new ScrollView(this);root.addView(scroll,-1,0);weight(scroll,1);
        body=new LinearLayout(this);body.setOrientation(1);scroll.addView(body);
        body.setPadding(dp(15),dp(16),dp(15),dp(12));
        nav=line(root,false,68);nav.setPadding(dp(12),0,dp(12),0);
    }
    void tabs(){
        String[] names={"⚙\n设置","◷\n开始","☷\n预设"};
        for(int i=0;i<3;i++){
            final int k=(i+1)%3;
            TextView v=action(nav,names[k],k==tab?ink:tab==1?0x990e3859:0xff939aa1,()->show(k));
            v.setTextSize(17);weight(v,1);
        }
    }
    void show(int which){
        tab=which;page=0;
        if(which==1)timer();
        else if(which==0)settings();
        else list();
        tabs();
    }
    @Override public void onBackPressed(){
        if(page==2)edit();
        else if(page==1)ask("放弃未保存的修改？",()->show(2));
        else if(tab!=1)show(1);
        else moveTaskToBack(true);
    }
    class PlanDrag implements View.OnTouchListener {
        final LinearLayout item;
        final Routine moving;
        final int original;
        int target,initialScroll;
        float start,raw;
        ScrollView scroll;
        boolean active;
        PlanDrag(LinearLayout item,Routine moving,int index){
            this.item=item;this.moving=moving;original=target=index;
        }
        final Runnable autoScroll=new Runnable(){
            public void run(){
                if(!active || !item.isAttachedToWindow())return;
                int[] xy=new int[2];scroll.getLocationOnScreen(xy);
                float y=raw-xy[1];
                int delta=y<dp(56)?-dp(7):y>scroll.getHeight()-dp(56)?dp(7):0;
                if(delta!=0){scroll.scrollBy(0,delta);update();}
                h.postDelayed(this,24);
            }
        };
        void update(){
            float dy=raw-start+scroll.getScrollY()-initialScroll;
            int stride=item.getHeight()+dp(12);
            dy=Math.max(-original*stride,Math.min((plans.size()-1-original)*stride,dy));
            item.setTranslationY(dy);
            target=original+Math.round(dy/stride);
            for(int i=0;i<plans.size();i++){
                if(i==original)continue;
                View other=body.getChildAt(i+1);
                other.setTranslationY(i>original&&i<=target?-stride:i<original&&i>=target?stride:0);
            }
        }
        public boolean onTouch(View v,MotionEvent e){
            raw=e.getRawY();
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    scroll=(ScrollView)body.getParent();
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                    initialScroll=scroll.getScrollY();start=raw;target=original;active=true;
                    item.setElevation(dp(9));item.setAlpha(.91f);h.post(autoScroll);break;
                case MotionEvent.ACTION_MOVE:
                    if(active)update();break;
                case MotionEvent.ACTION_CANCEL:
                case MotionEvent.ACTION_UP:
                    if(!active)break;
                    active=false;
                    h.removeCallbacks(autoScroll);
                    if(v.getParent()!=null)v.getParent().requestDisallowInterceptTouchEvent(false);
                    if(item.getParent()!=body)break;
                    item.setElevation(0);item.setAlpha(1f);
                    for(int i=0;i<plans.size();i++)body.getChildAt(i+1).setTranslationY(0);
                    if(e.getActionMasked()==MotionEvent.ACTION_UP && target!=original){
                        final int destination=target;
                        final LinearLayout listBody=body;
                        // Wait for Android to finish dispatching UP before replacing any views.
                        root.post(()->{
                            if(body!=listBody || !listBody.isAttachedToWindow()
                                    || plans.indexOf(moving)!=original)return;
                            int offset=scroll.getScrollY();
                            plans.remove(original);
                            plans.add(destination,moving);
                            selected=plans.indexOf(plan);
                            save();
                            show(2);
                            ScrollView fresh=(ScrollView)body.getParent();
                            fresh.post(()->fresh.scrollTo(0,offset));
                        });
                    }
                    break;
            }
            return true;
        }
    }
    void list(){
        screen("我的计划",0);
        LinearLayout heading=line(body,false,44);
        left(heading,"计划列表");txt(heading,"拖动 ☰ 排序",13,gray);
        for(int i=0;i<plans.size();i++){
            final int j=i;Routine r=plans.get(i);
            LinearLayout c=card();if(i==selected)shape(c,white,14,green);
            LinearLayout row=line(c,false,56);
            TextView handle=txt(row,"☰",21,gray);
            handle.setMinWidth(dp(42));handle.setMinHeight(dp(48));
            handle.setContentDescription("拖动排序 "+r.name);
            handle.setOnTouchListener(new PlanDrag(c,r,j));
            TextView name=left(row,"✎  "+r.name);
            name.setOnClickListener(v->{
                try{draft=decode(encode(r));}catch(JSONException ex){return;}
                editing=j;sorting=false;edit();
            });
            txt(row,clock(r.total()),14,gray);
            pill(row,"▶",()->{
                if(r.total()==0){msg("请先启用阶段");return;}
                Runnable choose=()->{reset();selected=j;plan=r;save();show(1);};
                if(started)ask("结束当前训练并切换计划？",choose);else choose.run();
            });
        }
        pill(body,"＋ 新增计划",()->{editing=-1;draft=new Routine("");sorting=false;edit();});
    }
    void edit(){
        screen("编辑计划",1);
        LinearLayout title=line(body,false,60);
        EditText name=input(title,draft.name);weight(name,1);
        Runnable capture=()->draft.name=name.getText().toString().trim();
        if(editing>=0)action(title,"删除",ink,()->{
            if(plans.size()==1){msg("至少保留一个计划");return;}
            ask("删除整个计划？",()->{
                if(editing==selected){reset();selected=0;}
                else if(editing<selected)selected--;
                plans.remove(editing);plan=plans.get(selected);save();show(2);
            });
        });
        action(title,sorting?"完成":"排序",ink,()->{capture.run();sorting=!sorting;edit();});
        for(int i=0;i<draft.stages.size();i++){
            final int j=i;Stage s=draft.stages.get(i);
            LinearLayout c=card(),row=line(c,false,44);
            left(row,(j+1)+"   "+(s.fullName()));txt(row,clock(s.seconds()),15,green);
            action(row,"  编辑",green,()->{capture.run();stage(j);});
            LinearLayout sub=line(c,false,60);
            if(sorting){
                if(i>0)action(sub,"上移",green,()->{capture.run();Collections.swap(draft.stages,j,j-1);edit();});
                if(i+1<draft.stages.size())action(sub,"下移",green,()->{capture.run();Collections.swap(draft.stages,j,j+1);edit();});
            }else{
                String[] names={"锻炼","休息","次数","组数"};
                for(int k=0;k<4;k++)weight(txt(sub,names[k]+"\n"+s.v[k+1]+(k<2?"s":""),13,ink),1);
            }
            action(sub,"删除",gray,()->ask("移除此阶段？",()->{capture.run();draft.stages.remove(j);edit();}));
            Switch sw=new Switch(this);sw.setChecked(s.enabled);sw.setOnCheckedChangeListener((v,on)->s.enabled=on);sub.addView(sw);
        }
        weight(pill(nav,"＋ 添加阶段",()->{capture.run();stage(-1);}),1);
        weight(action(nav,"保存计划",green,()->{
            capture.run();
            if(draft.name.isEmpty()||draft.total()==0){msg("请填写计划名称并启用至少一个阶段");return;}
            Runnable commit=()->{
                if(editing<0)plans.add(draft);else plans.set(editing,draft);
                if(editing==selected){reset();plan=draft;}
                save();show(2);
            };
            if(started&&editing==selected)ask("结束当前训练并保存？",commit);else commit.run();
        }),1);
    }
    void stage(int index){
        screen("编辑阶段",2);
        Stage s=index<0?new Stage("",5,30,10,8,1,30,0):draft.stages.get(index);
        int[] a=s.v.clone();
        CheckBox alternate=new CheckBox(this);alternate.setText("左右交替");
        alternate.setTextColor(ink);alternate.setChecked(s.alternate);
        body.addView(alternate,-1,dp(48));
        EditText name=input(body,s.name);
        name.setVisibility(s.alternate?View.GONE:View.VISIBLE);
        LinearLayout fields=line(body,false,60);
        EditText first=input(fields,s.first),second=input(fields,s.second);
        first.setHint("第一个名称");second.setHint("第二个名称");
        first.setContentDescription("单数次播报名称");second.setContentDescription("双数次播报名称");
        weight(first,1);weight(second,1);
        fields.setVisibility(s.alternate?View.VISIBLE:View.GONE);
        alternate.setOnCheckedChangeListener((v,on)->{
            fields.setVisibility(on?View.VISIBLE:View.GONE);
            name.setVisibility(on?View.GONE:View.VISIBLE);
        });
        action(body,"试听阶段播报",green,()->{
            String word=alternate.isChecked()?first.getText().toString().trim()+second.getText().toString().trim():name.getText().toString().trim();
            if(word.isEmpty()){msg("请填写阶段名称");return;}
            if(!db.getBoolean("voice",true)){msg("请先在设置中开启声音");return;}
            say(word+"，"+a[1]+"秒");
        });
        String[] titles={"准备时间","锻炼时间","休息","次数","组数","组间休息","阶段间休息"};
        int[] colors={0xffe4f2ff,0xffffede7,0xffdefbed,0xffe8edff,0xffededf0,0xfff0fccd,0xffdef9f3};
        for(int i=0;i<7;i++){
            int j=i;boolean count=i==3||i==4;
            if(i==4||i==6)line(body,false,14);
            LinearLayout c=card();shape(c,colors[i],12,0);
            LinearLayout row=line(c,false,44);left(row,titles[i]);
            TextView value=txt(row,count?""+a[i]:clock(a[i]),18,ink);
            c.setOnClickListener(v->{
                LinearLayout picks=new LinearLayout(this);picks.setGravity(Gravity.CENTER);
                NumberPicker majorPicker=new NumberPicker(this),minorPicker=new NumberPicker(this);
                majorPicker.setMinValue(count||j==1?1:0);majorPicker.setMaxValue(count?999:3600);
                if(!count){majorPicker.setMinValue(0);majorPicker.setMaxValue(60);}
                majorPicker.setValue(count?a[j]:a[j]/60);picks.addView(majorPicker);
                if(!count){
                    txt(picks,"分",16,ink);minorPicker.setMaxValue(59);minorPicker.setValue(a[j]%60);
                    picks.addView(minorPicker);txt(picks,"秒",16,ink);
                }
                new AlertDialog.Builder(this).setTitle(titles[j]).setView(picks).setNegativeButton("取消",null)
                    .setPositiveButton("确定",(d,k)->{
                        picks.clearFocus();a[j]=count?majorPicker.getValue():Math.max(j==1?1:0,majorPicker.getValue()*60+minorPicker.getValue());
                        value.setText(count?""+a[j]:clock(a[j]));
                    }).show();
            });
        }
        weight(pill(nav,"确定",()->{
            String n=alternate.isChecked()?first.getText().toString().trim()+second.getText().toString().trim():name.getText().toString().trim();
            if(n.isEmpty()){msg("请填写阶段名称");return;}
            Stage result=new Stage(n,a);result.enabled=s.enabled;
            result.alternate=alternate.isChecked();
            result.first=first.getText().toString().trim();
            result.second=second.getText().toString().trim();
            if(result.alternate&&(result.first.isEmpty()||result.second.isEmpty())){
                msg("请填写两个交替播报名称");return;
            }
            if(index<0)draft.stages.add(result);else draft.stages.set(index,result);
            edit();
        }),1);
    }
    void option(LinearLayout c,String title,String key,String[] labels){
        LinearLayout row=line(c,false,58);left(row,title);
        for(int i=0;i<labels.length;i++){
            int j=i;boolean active=db.getInt(key,0)==i;
            TextView v=action(row,labels[i],active?white:gray,()->{
                db.edit().putInt(key,j).apply();show(0);
                if(key.equals("tick"))tone();
                if(key.equals("buzz"))buzz();
                if(key.equals("pitch"))say("下一步，抱腿");
            });
            v.setMinWidth(dp(36));v.setTextSize(14);if(active)shape(v,green,24,0);
        }
    }
    void settings(){
        screen("设置",0);
        option(card(),"振动","buzz",new String[]{"关","轻","中","强"});
        LinearLayout c=card(),row=line(c,false,56);left(row,"声音");
        Switch sw=new Switch(this);sw.setChecked(db.getBoolean("voice",true));row.addView(sw);
        sw.setOnCheckedChangeListener((v,on)->{db.edit().putBoolean("voice",on).apply();if(!on)quiet();});
        option(c,"声音音调","pitch",new String[]{"标准","低","高"});
        option(c,"每秒提示音","tick",new String[]{"关","滴答","木鱼","水滴"});
        LinearLayout countdown=line(c,false,60);
        left(countdown,"结束倒计时");
        int count=db.getInt("countdown",3);
        action(countdown,count==0?"0 秒（关闭）  ›":count+" 秒  ›",green,()->{
            NumberPicker picker=new NumberPicker(this);
            picker.setMinValue(0);picker.setMaxValue(10);picker.setValue(count);
            picker.setWrapSelectorWheel(false);
            new AlertDialog.Builder(this).setTitle("倒计时秒数（0 为关闭）").setView(picker)
                .setNegativeButton("取消",null).setPositiveButton("确定",(d,k)->{
                    picker.clearFocus();
                    db.edit().putInt("countdown",picker.getValue()).apply();show(0);
                }).show();
        });
        action(c,"试听中文播报",green,()->{
            if(!sw.isChecked())sw.setChecked(true);
            say("抱腿十秒，休息五秒");
        });
        action(card(),"恢复默认设置",ink,()->ask("恢复声音和振动设置？不会删除计划。",()->{
            db.edit().remove("voice").remove("tick").remove("pitch").remove("countdown").remove("buzz").apply();show(0);
        }));
        LinearLayout bg=card();
        LinearLayout bgRow=line(bg,false,56);left(bgRow,"后台运行");
        Switch bgSw=new Switch(this);bgSw.setChecked(bgEnabled());bgRow.addView(bgSw);
        bgSw.setOnCheckedChangeListener((v,on)->{
            db.edit().putBoolean("bg",on).apply();
            if(on){msg("已开启后台运行");if(running)keepAlive();}
            else{TimerService.stop(this);msg("已关闭：锁屏或切到其他应用时计时会暂停");}
        });
        TextView note=txt(bg,"开启后锁屏、切到其他应用也能继续计时和语音提示；训练期间通知栏会显示一条常驻通知。",14,gray);
        note.setGravity(Gravity.START);note.setPadding(dp(6),dp(2),dp(6),dp(6));
        action(bg,"通知权限："+(notifyAllowed()?"已允许":"未允许")+"  ›",notifyAllowed()?ink:green,()->{
            if(!notifyAllowed() && Build.VERSION.SDK_INT>=33)
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},9);
            else openNotificationSettings();
        });
        action(bg,"电池优化 / 自启动  ›",ink,()->openBatterySettings());
        TextView note2=txt(bg,"部分手机（华为、小米、OPPO 等）还需在系统里允许本应用「后台活动 / 自启动 / 忽略电池优化」，否则深度休眠时仍可能被系统结束。",14,gray);
        note2.setGravity(Gravity.START);note2.setPadding(dp(6),dp(2),dp(6),dp(6));
        txt(body,"计划和设置仅保存在本机",14,gray);
    }
    boolean bgEnabled(){return db.getBoolean("bg",true);}
    boolean notifyAllowed(){
        return Build.VERSION.SDK_INT<33 || checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                ==android.content.pm.PackageManager.PERMISSION_GRANTED;
    }
    void openNotificationSettings(){
        try{
            Intent i;
            if(Build.VERSION.SDK_INT>=26)
                i=new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName());
            else
                i=new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:"+getPackageName()));
            startActivity(i);
        }catch(RuntimeException e){msg("无法打开系统设置");}
    }
    void openBatterySettings(){
        try{
            startActivity(new Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        }catch(RuntimeException e){
            try{
                startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:"+getPackageName())));
            }catch(RuntimeException e2){msg("无法打开系统设置");}
        }
    }
    TextToSpeech tts;
    boolean ready;
    String pending;
    long requested;
    ToneGenerator generator;
    MediaPlayer clip;
    static final String[] cues={"准备","锻炼","休息","组间休息","阶段间休息","抱腿","热身","开合跳","训练","训练完成","五点支撑","抬腿","近小燕","左侧","右侧","左","右","左腿","右腿","左手","右手","左抱腿","右抱腿","工作","示例-单阶段","示例-多阶段"};
    AudioTrack speech;
    final HashMap<Character,byte[]> syllables=new HashMap<>();
    static String number(int n){
        String digits="零一二三四五六七八九";
        if(n<10)return ""+digits.charAt(n);
        int base=n>=1000?1000:n>=100?100:10;
        String unit=base==1000?"千":base==100?"百":"十";
        int rest=n%base;
        return (base==10&&n<20?"":number(n/base))+unit+(rest==0?"":(rest<base/10?"零":"")+(rest>=10&&rest<20?"一":"")+number(rest));
    }
    boolean offline(String text){
        try{
            if(syllables.isEmpty()){
                try(java.io.DataInputStream in=new java.io.DataInputStream(new java.io.BufferedInputStream(getResources().openRawResource(R.raw.mandarin)))){
                    int n=in.readInt();
                    for(int i=0;i<n;i++){
                        byte[] codes=new byte[in.readInt()];in.readFully(codes);
                        byte[] data=new byte[in.readInt()];in.readFully(data);
                        for(char c:new String(codes,"UTF-8").toCharArray())syllables.put(c,data);
                    }
                }
            }
            int idx=text.lastIndexOf("，");
            if(idx>=0 && text.endsWith("秒")){
                String duration=text.substring(idx+1,text.length()-1);
                if(duration.matches("[0-9]{1,4}"))text=text.substring(0,idx+1)+number(Integer.parseInt(duration))+"秒";
            }
            java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();
            for(char c:text.toUpperCase(Locale.ROOT).toCharArray()){
                if("，,。 .、/：-".indexOf(c)>=0){bytes.write(new byte[3500]);continue;}
                if(c>='0'&&c<='9')c="零一二三四五六七八九".charAt(c-'0');
                byte[] data=syllables.get(c);
                if(data==null)return false;
                bytes.write(data);
            }
            byte[] pcm=bytes.toByteArray();
            if(pcm.length<2)return false;
            int pitch=db.getInt("pitch",0);
            speech=new AudioTrack(AudioManager.STREAM_MUSIC,pitch==1?20500:pitch==2?26500:23800,
                AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT,pcm.length,AudioTrack.MODE_STATIC);
            if(speech.write(pcm,0,pcm.length)!=pcm.length){stopClip();return false;}
            speech.play();
            android.util.Log.i("TimerAudio","Offline stage PCM bytes="+pcm.length+" state="+speech.getPlayState());
            return true;
        }catch(Exception ex){stopClip();return false;}
    }
    boolean offlinePlaying(){
        return speech!=null && speech.getPlaybackHeadPosition()<speech.getBufferSizeInFrames();
    }
    void stopClip(){
        if(speech!=null){speech.release();speech=null;}
        if(clip!=null){clip.release();clip=null;}
    }
    boolean playFile(String file,String following){
        return playFile(file,following,null);
    }
    boolean playFile(String file,String following,String lastFile){
        stopClip();
        try{
            int id=getResources().getIdentifier(file,"raw",getPackageName());
            clip=MediaPlayer.create(this,id);
            if(clip==null)return false;
            int pitch=db.getInt("pitch",0);
            if(pitch!=0)clip.setPlaybackParams(new PlaybackParams().setPitch(pitch==1?.82f:1.16f));
            clip.setOnCompletionListener(player->{
                if(player!=clip)return;
                stopClip();
                if(following!=null)playFile(following,lastFile);
            });
            clip.start();
            android.util.Log.i("TimerAudio",file+" playing="+clip.isPlaying());
            return true;
        }catch(RuntimeException e){stopClip();return false;}
    }
    boolean local(String text){
        quiet();
        if(text.equals("抱腿十秒，休息五秒"))return playFile("preview",null);
        if(text.matches("[1-9]|10"))return playFile("count"+text,null);
        int split=text.lastIndexOf("，");
        String word=split<0?text:text.substring(0,split);
        if(split>0 && word.startsWith("准备，")){
            int nameId=Arrays.asList(cues).indexOf(word.substring(3));
            String seconds=text.substring(split+1,text.length()-1);
            if(nameId>=0 && seconds.matches("[1-9]|[1-5][0-9]|60"))
                return playFile("word0","word"+nameId,"duration"+seconds);
            return false;
        }
        int i=Arrays.asList(cues).indexOf(word);
        if(i<0)return false;
        if(split<0)return playFile("word"+i,null);
        String duration=text.substring(split+1,text.length()-1);
        if(!duration.matches("[1-9]|[1-5][0-9]|60"))return false;
        return playFile("word"+i,"duration"+duration);
    }
    void quiet(){
        stopClip();
        pending=null;
        try{if(ready)tts.stop();}catch(RuntimeException ignored){}
    }
    void say(String text){
        if(!db.getBoolean("voice",true))return;
        if(local(text)||offline(text))return;
        stopClip();
        pending=text;requested=SystemClock.elapsedRealtime();
        if(tts==null){
            try{
                tts=new TextToSpeech(this,result->h.post(()->{
                    if(isDestroyed()||tts==null)return;
                    try{ready=result==TextToSpeech.SUCCESS && tts.setLanguage(Locale.SIMPLIFIED_CHINESE)>=0;}
                    catch(RuntimeException ex){ready=false;}
                    if(!ready){msg("当前文字无法合成，请检查中文语音服务");return;}
                    if(pending!=null&&SystemClock.elapsedRealtime()-requested<2500)speak();
                }));
            }catch(RuntimeException ex){msg("语音服务不可用");}
        }else if(ready)speak();else msg("中文语音服务尚未就绪");
    }
    void speak(){
        try{
            int pitch=db.getInt("pitch",0);
            tts.setPitch(pitch==1?.8f:pitch==2?1.2f:1f);
            if(tts.speak(pending,TextToSpeech.QUEUE_FLUSH,null,"timer")==TextToSpeech.ERROR)
                msg("中文语音服务未响应");
        }catch(RuntimeException ignored){}
        pending=null;
    }
    void buzz(){
        int level=db.getInt("buzz",0);
        if(level>0)((Vibrator)getSystemService(VIBRATOR_SERVICE)).vibrate(level*75L);
    }
    void tone(){
        int k=db.getInt("tick",0);if(k==0)return;
        try{
            if(generator==null)generator=new ToneGenerator(AudioManager.STREAM_MUSIC,35);
            generator.startTone(new int[]{0,ToneGenerator.TONE_PROP_BEEP,ToneGenerator.TONE_PROP_ACK,ToneGenerator.TONE_PROP_BEEP2}[k],85);
        }catch(RuntimeException ignored){}
    }
    String clock(long seconds){
        return String.format(Locale.ROOT,"%02d:%02d",seconds/60,seconds%60);
    }
    class Dial extends View{
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Dial(){super(MainActivity.this);}
        protected void onDraw(Canvas canvas){
            float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(x,y)-dp(10);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(6));p.setColor(0x20000000);
            canvas.drawCircle(x,y,r,p);p.setColor(white);p.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawArc(x-r,y-r,x+r,y+r,-90,360*ratio,false,p);
            p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(r*.13f);
            if(p.measureText(topText)>r*1.65f)p.setTextSize(p.getTextSize()*r*1.65f/p.measureText(topText));
            canvas.drawText(topText,x,y-r*.46f,p);
            p.setTextSize(r*.60f);if(p.measureText(digits)>r*1.7f)p.setTextSize(p.getTextSize()*r*1.7f/p.measureText(digits));
            canvas.drawText(digits,x,y+r*.18f,p);
            p.setTextSize(r*.18f);canvas.drawText(bottomText,x,y+r*.59f,p);
        }
    }
    Dial dial;
    float ratio;
    String topText="",digits="",bottomText="";
    TextView[] bars=new TextView[3];
    TextView remaining,play;
    TextView bar(String title){
        LinearLayout row=line(root,false,42);
        shape(row,0x08ffffff,12,0x60ffffff);
        txt(row,"  "+title+" ",16,white);
        TextView v=txt(row,"",15,white);v.setSingleLine(true);weight(v,1);
        v.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);line(root,false,7);return v;
    }
    void timer(){
        root.removeAllViews();root.setPadding(dp(16),0,dp(16),0);
        txt(root,plan.name,17,white).setSingleLine(true);
        bars[0]=bar("阶段");bars[1]=bar("组数");bars[2]=bar("次数");
        remaining=txt(root,"",16,white);
        dial=new Dial();root.addView(dial,-1,0);weight(dial,1);
        LinearLayout controls=line(root,false,82);
        weight(action(controls,"↻\n重置",white,()->{reset();drawTimer();}),1);
        play=action(controls,"",white,()->{if(running)pause();else resumeTimer();drawTimer();});
        weight(play,1);
        weight(action(controls,"▶│\n跳过",white,()->{
            Position x=plan.at(position()/1000);if(x==null)return;
            boolean was=running;pause();elapsed=x.end*1000;started=true;
            announced=-1;if(was)resumeTimer();else drawTimer();
        }),1);
        for(int i=0;i<3;i++)((TextView)controls.getChildAt(i)).setTextSize(21);
        nav=line(root,false,68);
        total=plan.total();drawTimer();
    }
    String numbers(int n,int current){
        int begin=Math.max(1,Math.min(current-3,n-6));
        StringBuilder s=new StringBuilder();
        for(int i=begin;i<=Math.min(n,begin+6);i++)
            s.append(i==current?"【"+i+"】":""+i).append("   ");
        if(n>7)s.append("/ ").append(n);
        return s.toString();
    }
    boolean introducing;
    long introStart;
    long position(){return elapsed+(running&&!introducing?SystemClock.elapsedRealtime()-since:0);}
    long announced=-1,second=-1;
    void drawTimer(){
        if(tab!=1||page!=0)return;
        long ms=position(),sec=ms/1000;
        Position x=plan.at(sec);
        boolean done=x==null;
        int bg=!started||done||x.type==0?blue:x.type==1?0xffed845f:0xff23bc88;
        root.setBackgroundColor(bg);getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);
        bars[0].setText(done?plan.name:(x.stageIndex+1)+"   "+(plan.stageTitle(x)));
        bars[1].setText(done?"—":numbers(x.stage.v[4],started?x.group:0));
        bars[2].setText(done?"—":numbers(x.stage.v[3],started?x.rep:0));
        remaining.setText("◷  "+clock(Math.max(0,total-sec)));
        ratio=done?1:!started?0:1-(x.end*1000-ms)/(1000f*x.duration);
        topText=!started?"总时长":done?"训练完成":plan.stageTitle(x);
        
        digits=clock(!started?total:done?0:x.end-sec);
        bottomText=!started?"准备":done?"完成":Routine.labels[x.type];
        if(bottomText.length()>9)bottomText=bottomText.substring(0,8)+"…";
        if(introducing){topText=plan.name;bottomText="即将开始";digits=clock(total);}
        play.setText(running?"Ⅱ\n暂停":!started?"▶\n开始":done?"▶\n重来":"▶\n继续");
        dial.setContentDescription(topText+" "+digits+" "+bottomText);dial.invalidate();
    }
    void pause(){
        elapsed=position();introducing=false;h.removeCallbacks(beginAfterIntro);running=false;h.removeCallbacks(tick);quiet();
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        TimerService.stop(this);
    }
    void keepAlive(){
        if(!bgEnabled()){
            if(!db.getBoolean("bgWarned",false)){
                db.edit().putBoolean("bgWarned",true).apply();
                msg("后台运行已关闭：锁屏或切到其他应用时计时会暂停，可在「设置 → 后台运行」开启");
            }
            return;
        }
        if(!notifyAllowed()){
            if(!db.getBoolean("bgAsked",false)){
                db.edit().putBoolean("bgAsked",true).apply();
                new AlertDialog.Builder(this).setTitle("开启后台运行")
                    .setMessage("锁屏或切到其他应用后继续计时和语音提示，需要一条常驻通知（显示当前阶段和剩余时间）。\n\n请在下一步的系统弹窗里选择「允许」。")
                    .setNegativeButton("暂不开启",(a,b)->TimerService.start(this))
                    .setPositiveButton("允许通知",(a,b)->{
                        requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},9);
                        TimerService.start(this);
                    }).show();
                return;
            }
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},9);
            msg("通知未允许：计时仍会继续，但锁屏后看不到进度通知");
        }
        TimerService.start(this);
    }
    void reset(){pause();elapsed=0;started=false;announced=second=-1;}
    void resumeTimer(){
        if(elapsed>=total*1000)reset();
        boolean firstStart=!started;
        since=SystemClock.elapsedRealtime();running=started=true;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        keepAlive();
        if(firstStart && db.getBoolean("voice",true)){
            introducing=true;
            introStart=since;
            say(plan.name);
            h.postDelayed(beginAfterIntro,100);
        }else tick.run();
    }
    final Runnable beginAfterIntro=new Runnable(){
        public void run(){
            if(!running||!introducing)return;
            long waited=SystemClock.elapsedRealtime()-introStart;
            boolean busy=clip!=null||offlinePlaying()||(pending!=null&&waited<2500);
            try{busy|=ready&&tts.isSpeaking();}catch(RuntimeException ignored){}
            if(busy && waited<20000){h.postDelayed(this,60);return;}
            introducing=false;
            since=SystemClock.elapsedRealtime();
            tick.run();
        }
    };
    final Runnable tick=new Runnable(){
        public void run(){
            long sec=position()/1000;
            Position x=plan.at(sec);
            if(x==null){pause();buzz();say("训练完成");drawTimer();return;}
            if(announced!=x.end){
                announced=x.end;buzz();say(plan.announcement(x,x.end-sec));
            }else if(second!=sec){
                int number=Routine.countdown(x,sec,db.getInt("countdown",3));
                if(number>0 && db.getBoolean("voice",true)){if(!offlinePlaying() && (x.type!=0 || (clip==null && pending==null && (!ready || !tts.isSpeaking()))))say(""+number);}
                else tone();
            }
            if(second!=sec)drawTimer();
            second=sec;
            TimerService.update(MainActivity.this,plan.name,
                (x.stageIndex+1)+" "+plan.stageTitle(x)+" · "+Routine.labels[x.type]+" · 剩余 "+clock(x.end-sec),
                (int)Math.min(sec,total),(int)total);
            h.postDelayed(this,Math.min(120,1000-position()%1000));
        }
    };
    @Override protected void onDestroy(){
        pause();h.removeCallbacksAndMessages(null);
        if(tts!=null)tts.shutdown();
        if(generator!=null)generator.release();
        super.onDestroy();
    }
}
