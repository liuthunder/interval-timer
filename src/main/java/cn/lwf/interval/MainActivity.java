package cn.lwf.interval;

import android.app.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;
import android.content.SharedPreferences;
import android.speech.tts.TextToSpeech;
import android.text.*;
import java.util.Locale;

public class MainActivity extends Activity {
    static final int BG=0xff176bb2, PANEL=0xff1b2b37, GREEN=0xff73efbc, WHITE=0xffeff6ff, DIM=0xffaec3d1;
    final Handler handler=new Handler(Looper.getMainLooper());
    final EditText[] inputs=new EditText[6];
    LinearLayout body,settings;
    ScrollView scroll;
    TextView stage,time,next,status,start,reset;
    Dial progress;
    class Dial extends View {
        int max=1,value;
        final android.graphics.Paint pen=new android.graphics.Paint(1);
        Dial(){super(MainActivity.this);pen.setStyle(android.graphics.Paint.Style.STROKE);
            pen.setStrokeWidth(dp(8));pen.setStrokeCap(android.graphics.Paint.Cap.ROUND);}
        void setMax(int m){max=m;}
        int getMax(){return max;}
        void setProgress(int v){value=v;invalidate();}
        protected void onDraw(android.graphics.Canvas c){
            float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(x,y)-dp(8);
            pen.setColor(0x40ffffff);c.drawCircle(x,y,r,pen);
            pen.setColor(WHITE);c.drawArc(x-r,y-r,x+r,y+r,-90,360f*value/max,false,pen);
        }
    }
    EditText names;
    Switch voice;
    SharedPreferences prefs;
    TextToSpeech tts;
    boolean ready,running,warned;
    Plan plan;
    int index,rounds,last,groups;
    long deadline,left;
    int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    void box(View v,int color){
        GradientDrawable d=new GradientDrawable();
        d.setCornerRadius(dp(16)); d.setColor(color); v.setBackground(d);
    }
    LinearLayout row(LinearLayout parent){
        LinearLayout r=new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        parent.addView(r,-1,-2); return r;
    }
    TextView label(LinearLayout p,String s,int size,int color){
        TextView v=new TextView(this); v.setText(s); v.setTextSize(size); v.setTextColor(color);
        v.setGravity(Gravity.CENTER); v.setPadding(dp(4),dp(7),dp(4),dp(7));
        if(p.getOrientation()==0)p.addView(v,new LinearLayout.LayoutParams(0,-2,1));
        else p.addView(v,-1,-2);
        return v;
    }
    TextView button(LinearLayout p,String s,int bg,View.OnClickListener listener){
        TextView v=label(p,s,18,bg==GREEN?BG:WHITE); box(v,bg);
        v.setMinHeight(dp(52)); v.setOnClickListener(listener); v.setFocusable(true);return v;
    }
    EditText field(String value,int max){
        EditText e=new EditText(this); e.setSingleLine(); e.setTextColor(GREEN);
        e.setGravity(Gravity.CENTER); e.setSelectAllOnFocus(true);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});
        e.setText(value);return e;
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        prefs=getSharedPreferences("timer",0);
        scroll=new ScrollView(this); scroll.setBackgroundColor(BG);
        body=new LinearLayout(this); body.setOrientation(1);
        body.setPadding(dp(20),dp(16),dp(20),dp(24));scroll.addView(body);
        setContentView(scroll);
        label(body,"间 歇 计 时 器",16,DIM);
        stage=label(body,"准备开始",24,GREEN);
        FrameLayout ring=new FrameLayout(this);
        body.addView(ring,-1,dp(230));
        progress=new Dial();ring.addView(progress,-1,-1);
        time=new TextView(this);time.setTextSize(50);time.setGravity(Gravity.CENTER);
        time.setTextColor(WHITE);time.setTypeface(android.graphics.Typeface.MONOSPACE);
        ring.addView(time,-1,-1);
        next=label(body,"",16,DIM);
        LinearLayout actions=row(body);
        start=button(actions,"开始",GREEN,v->toggle());
        actions.addView(new View(this),dp(12),1);
        reset=button(actions,"重置",PANEL,v->idle());
        actions.addView(new View(this),dp(12),1);
        button(actions,"跳过",PANEL,v->{
            if(plan==null || index>=plan.steps.size())return;
            if(tts!=null)tts.stop();
            if(running){handler.removeCallbacks(tick);deadline=now();tick.run();}
            else {left=0;toggle();}
        });
        settings=new LinearLayout(this); settings.setOrientation(1);
        body.addView(settings,-1,-2);
        label(settings,"训练设置",16,DIM);
        button(settings,"抱腿预设   ·   3 组 × 10 次",PANEL,v->{
            int[] preset={0,10,8,10,3,30};
            for(int j=0;j<6;j++)inputs[j].setText(""+preset[j]);
            names.setText("抱腿");preview();
        });
        String[] labels={"准备（秒）","训练（秒）","次间休息（秒）","每组次数","组数","组间休息（秒）"};
        int[] defaults={5,30,10,8,1,30};
        for(int i=0;i<6;i++){
            LinearLayout line=row(settings);
            label(line,labels[i],16,WHITE);
            EditText e=inputs[i]=field(""+prefs.getInt("v"+i,defaults[i]),4);
            e.setInputType(InputType.TYPE_CLASS_NUMBER);
            line.addView(e,new LinearLayout.LayoutParams(0,dp(48),1));
            e.addTextChangedListener(new TextWatcher(){
                public void beforeTextChanged(CharSequence s,int a,int b,int c){}
                public void onTextChanged(CharSequence s,int a,int b,int c){}
                public void afterTextChanged(Editable s){if(names!=null && plan==null)preview();}
            });
        }
        label(settings,"每次动作（用逗号分隔，依次循环）",14,DIM);
        names=field(prefs.getString("names","训练"),240);
        names.setHint("例如 深蹲，开合跳");settings.addView(names,-1,dp(52));
        LinearLayout audio=row(body);
        voice=new Switch(this); voice.setText("中文播报  "); voice.setTextColor(WHITE);
        voice.setChecked(prefs.getBoolean("voice",true));
        voice.setOnCheckedChangeListener((b,on)->{
            prefs.edit().putBoolean("voice",on).apply();
            if(!on && tts!=null)tts.stop();
        });
        audio.addView(voice,new LinearLayout.LayoutParams(0,dp(56),2));
        button(audio,"试听",PANEL,v->{voice.setChecked(true);say("还有三秒，下一步，深蹲");});
        status=label(body,"正在加载语音…",13,DIM);
        tts=new TextToSpeech(this,result->handler.post(()->{
            if(isDestroyed())return;
            ready=result==TextToSpeech.SUCCESS && tts.setLanguage(Locale.SIMPLIFIED_CHINESE)>=0;
            status.setText(ready?"阶段切换时播报，提前 3 秒提示下一步":"请在系统文字转语音设置中安装中文语音包");
        }));
        idle();
    }
    void say(String text){
        if(ready && voice.isChecked() && tts.speak(text,TextToSpeech.QUEUE_FLUSH,null,"step")==TextToSpeech.ERROR)
            status.setText("播报失败，请检查系统语音引擎");
    }
    String clock(int s){return String.format(Locale.ROOT,"%02d:%02d",s/60,s%60);}
    Plan read(boolean save){
        int[] a=new int[inputs.length];
        SharedPreferences.Editor editor=prefs.edit();
        for(int i=0;i<6;i++){
            try{a[i]=Integer.parseInt(inputs[i].getText().toString());}
            catch(NumberFormatException ex){return null;}
            if(a[i]<(i==1||i==3||i==4?1:0)||a[i]>(i==3?999:i==4?50:3600))return null;
            editor.putInt("v"+i,a[i]);
        }
        rounds=a[3];groups=a[4];
        String text=names.getText().toString();
        if(save)editor.putString("names",text).apply();
        return new Plan(a[0],a[1],a[2],rounds,text.split("[,，、]",-1),groups,a[5]);
    }
    void preview(){
        Plan p=read(false);
        time.setText(p==null?"--:--":clock(p.total));
        stage.setText("准备开始   ·   总时长");
        next.setText(p==null?"时长最多 3600 秒，训练至少 1 秒，次数 1–999，组数 1–50":groups+" 组 × "+rounds+" 次   ·   每次 "+inputs[1].getText()+" 秒");
    }
    void stop(){
        handler.removeCallbacks(tick);running=false;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if(tts!=null)tts.stop();
    }
    void idle(){
        stop();scroll.setBackgroundColor(BG);plan=null;settings.setVisibility(View.VISIBLE);stage.setText("准备开始");
        progress.setProgress(0);start.setText("开始");preview();
    }
    long now(){return SystemClock.elapsedRealtime();}
    void toggle(){
        if(running){
            left=Math.max(0,deadline-now());stop();start.setText("继续");return;
        }
        if(plan==null || index>=plan.steps.size()){
            plan=read(true);if(plan==null){preview();return;}
            settings.setVisibility(View.GONE);scroll.scrollTo(0,0);
            index=0;left=plan.steps.get(0).seconds*1000L;last=-1;warned=false;
        }
        running=true;start.setText("暂停");
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        deadline=now()+left;tick.run();
    }
    final Runnable tick=new Runnable(){
        public void run(){
            long t=now();
            while(t>=deadline){
                if(++index>=plan.steps.size()){
                    stop();stage.setText("训练完成");time.setText("00:00");
                    next.setText("已完成 "+groups+" 组 × "+rounds+" 次");progress.setProgress(progress.getMax());
                    start.setText("再来一次");say("训练完成");return;
                }
                deadline+=plan.steps.get(index).seconds*1000L;last=-1;warned=false;
            }
            Plan.Step step=plan.steps.get(index);
            int remain=(int)(deadline-t+999)/1000;
            progress.setMax(step.seconds*1000);
            progress.setProgress(progress.getMax()-(int)(deadline-t));
            if(last!=remain){
                boolean end=index+1==plan.steps.size();
                String after=end?"训练完成":"下一步，"+plan.steps.get(index+1).name;
                if(last<0){
                    stage.setText(step.name+"  ·  "+step.group+"/"+groups+" 组  "+step.round+"/"+rounds+" 次");
                    scroll.setBackgroundColor(step.name.contains("休息")?0xff087f70:step.name.equals("准备")?BG:0xffb54132);
                    next.setText(end?"本阶段结束后完成训练":after+"  "+plan.steps.get(index+1).seconds+" 秒");
                    say(step.name+"，"+remain+"秒");
                }else if(remain==3 && step.seconds>=5 && !warned){
                    warned=true;say(end?"最后三秒":after);
                }
                last=remain;time.setText(clock(remain));
            }
            handler.postDelayed(this,Math.min(80,deadline-t));
        }
    };
    @Override protected void onDestroy(){
        stop();if(tts!=null)tts.shutdown();super.onDestroy();
    }
}
