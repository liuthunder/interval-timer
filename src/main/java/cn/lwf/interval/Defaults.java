package cn.lwf.interval;

/**
 * 内置默认配置。
 *
 * 内容取自用户在真机上配置好的「平躺练腰」计划（v2.10 截图核对）：
 *   1 抬右腿抬左腿  锻炼10s 休息5s 次数20 组数3   合计 15:50（左右交替：抬右腿 / 抬左腿）
 *   2 五点          锻炼5s  休息5s 次数10 组数3   合计 05:55（准备10s）
 *   3 抱腿          锻炼10s 休息8s 次数10 组数3   合计 09:41
 * 三个阶段的「准备」除五点外均为 5s，「组间休息」均为 30s，「阶段间休息」为 0。
 */
final class Defaults {
    private Defaults() {}

    static final int PREPARE = 5;
    static final int GROUP_REST = 30;
    static final int STAGE_GAP = 0;

    /** 阶段参数顺序：准备, 锻炼, 休息, 次数, 组数, 组间休息, 阶段间休息 */
    static Routine.Stage stage(String name, int prepare, int work, int rest, int reps, int groups) {
        return new Routine.Stage(name, prepare, work, rest, reps, groups, GROUP_REST, STAGE_GAP);
    }

    /** 默认计划：平躺练腰 */
    static Routine flatBack() {
        Routine r = new Routine("平躺练腰");

        Routine.Stage leg = stage("抬右腿抬左腿", PREPARE, 10, 5, 20, 3);
        leg.alternate = true;
        leg.first = "抬右腿";
        leg.second = "抬左腿";
        r.stages.add(leg);

        r.stages.add(stage("五点", 10, 5, 5, 10, 3));
        r.stages.add(stage("抱腿", PREPARE, 10, 8, 10, 3));
        return r;
    }
}
