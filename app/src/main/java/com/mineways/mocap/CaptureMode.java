package com.mineways.mocap;

import java.util.ArrayList;
import java.util.List;

/**
 * 针对性动捕模式：把「手机采集到的姿态」按不同玩法映射成不同骨骼动画。
 *
 * <p>两种映射：
 * <ul>
 *   <li>{@link Map#LIMB}：沿肢体方向拟合（原单设备路径，适合绑在手臂/腿上）；</li>
 *   <li>{@link Map#DIRECT}：手机姿态直接当武器/物品姿态（屏幕朝上、顶端朝前），
 *       适合握剑、握枪、把手机当被丢出的物品。</li>
 * </ul>
 *
 * <p>每个模式还带：基准姿态（rest，内部欧拉角）、联动骨增益（身体/头）、
 * 副手基准与脚本动作（托护木、换弹、拔枪、投掷）。
 */
public final class CaptureMode {

    public enum Map { LIMB, DIRECT }

    /** 副手脚本动作。 */
    public enum Ghost {
        /** 副手保持静止（只做轻微跟随）。 */
        NONE,
        /** 副手托举（持枪护木、持剑护腕）。 */
        SUPPORT,
        /** 换弹：副手伸向弹匣再拍回。 */
        RELOAD,
        /** 投掷：主手由后摆到前甩（物品模式下手机就是被丢出的物品）。 */
        THROW,
        /** 拿出物品：主手由下往上抬。 */
        DRAW,
        /** 收起物品：主手由身前放回腰侧。 */
        PUT_AWAY,
        /** 后坐：在最快时刻给主骨与身体一个短促回弹。 */
        RECOIL
    }

    public final String key;
    public final String group;
    public final String label;
    public final String hint;
    public final String animName;
    public final Map map;
    /** DIRECT 模式写入的骨骼名（rightArm / leftArm / item / body）。 */
    public final String bone;
    /** 主骨基准角（内部欧拉，度）。 */
    public final double[] rest;
    public final double[] gain;
    public final boolean loop, hold;
    /** 联动：body / head 跟随主骨的比例。 */
    public final double bodyX, bodyY, headX, headY;
    /** 副手基准角。 */
    public final double[] offRest;
    public final Ghost ghost;

    public CaptureMode(String key, String group, String label, String hint, String animName,
                       Map map, String bone, double[] rest, boolean loop, boolean hold,
                       double bodyX, double bodyY, double headX, double headY,
                       double[] offRest, Ghost ghost) {
        this(key, group, label, hint, animName, map, bone, rest, new double[]{1, 1, 1},
                loop, hold, bodyX, bodyY, headX, headY, offRest, ghost);
    }

    public CaptureMode(String key, String group, String label, String hint, String animName,
                       Map map, String bone, double[] rest, double[] gain, boolean loop, boolean hold,
                       double bodyX, double bodyY, double headX, double headY,
                       double[] offRest, Ghost ghost) {
        this.key = key;
        this.group = group;
        this.label = label;
        this.hint = hint;
        this.animName = animName;
        this.map = map;
        this.bone = bone;
        this.rest = rest;
        this.gain = gain;
        this.loop = loop;
        this.hold = hold;
        this.bodyX = bodyX;
        this.bodyY = bodyY;
        this.headX = headX;
        this.headY = headY;
        this.offRest = offRest;
        this.ghost = ghost;
    }

    public String title() {
        return group.isEmpty() ? label : group + " · " + label;
    }

    /** 自由肢体：不做玩法特化，沿用原来的肢体方向拟合。 */
    public static CaptureMode free() {
        return new CaptureMode("free", "通用", "自由肢体", "把手机绑在肢体上，选一根骨采集；进入后先静止 2 秒校准。",
                "sensor", Map.LIMB, "rightArm", new double[]{0, 0, 0}, true, true,
                0, 0, 0, 0, new double[]{0, 0, 0}, Ghost.NONE);
    }

    /** 全部模式（界面下拉框顺序）。 */
    public static List<CaptureMode> all() {
        List<CaptureMode> l = new ArrayList<CaptureMode>();
        l.add(free());

        // ---------------- 剑
        l.add(new CaptureMode("sword_draw", "剑", "出剑", "手机模拟角色手里的剑：先压到腰侧，向外抽出，再抬到身前。",
                "sword_draw", Map.DIRECT, "rightArm", new double[]{-25, 0, 8}, false, true,
                0.04, 0.16, 0.03, 0.12, new double[]{0, 0, 0}, Ghost.SUPPORT));
        l.add(new CaptureMode("sword_attack", "剑", "攻击", "手机模拟角色手里的剑：从举剑到劈下，注意手腕下压的终点。",
                "sword_attack", Map.DIRECT, "rightArm", new double[]{-70, 0, 4}, false, true,
                0.12, 0.28, 0.08, 0.16, new double[]{0, 0, 0}, Ghost.SUPPORT));
        l.add(new CaptureMode("sword_sheathe", "剑", "收剑", "手机模拟角色手里的剑：反向做出剑，从身前沿原路回到腰侧。",
                "sword_sheathe", Map.DIRECT, "rightArm", new double[]{-62, 0, 4}, false, true,
                0.05, 0.16, 0.03, 0.10, new double[]{0, 0, 0}, Ghost.SUPPORT));
        l.add(new CaptureMode("sword_idle", "剑", "持剑待机", "剑尖朝前待机：小幅度呼吸与手腕微动即可。",
                "sword_idle", Map.DIRECT, "rightArm", new double[]{-52, 0, 6}, true, false,
                0.02, 0.06, 0.02, 0.05, new double[]{0, 0, 0}, Ghost.SUPPORT));
        l.add(new CaptureMode("sword_block", "剑", "格挡", "横剑挡在身前：保持住，录呼吸与轻微晃动。",
                "sword_block", Map.DIRECT, "rightArm", new double[]{-86, 0, -8}, true, false,
                0.02, 0.04, 0.02, 0.04, new double[]{0, 0, 0}, Ghost.NONE));

        // ---------------- 枪
        l.add(new CaptureMode("gun_hold", "枪", "持枪", "手机模拟角色手里的枪：右手前伸，左手托护木；先录一段待机呼吸。",
                "gun_hold", Map.DIRECT, "rightArm", new double[]{-88, 0, 6}, true, false,
                0.02, 0.05, 0.02, 0.06, new double[]{-82, 0, -22}, Ghost.SUPPORT));
        l.add(new CaptureMode("gun_draw", "枪", "拿枪", "手机模拟角色手里的枪：从腰侧拔枪，抬到瞄准线；末端稳住。",
                "gun_draw", Map.DIRECT, "rightArm", new double[]{-55, 0, 10}, false, true,
                0.03, 0.10, 0.02, 0.08, new double[]{-45, 0, -15}, Ghost.SUPPORT));
        l.add(new CaptureMode("gun_holster", "枪", "收枪", "手机模拟角色手里的枪：从瞄准线放下，回到腰侧。",
                "gun_holster", Map.DIRECT, "rightArm", new double[]{-45, 0, 10}, false, true,
                0.02, 0.08, 0.02, 0.06, new double[]{-35, 0, -12}, Ghost.SUPPORT));
        l.add(new CaptureMode("gun_aim", "枪", "瞄准", "枪口锁定前方：录呼吸与极小抖动。",
                "gun_aim", Map.DIRECT, "rightArm", new double[]{-90, 0, 4}, true, false,
                0.00, 0.02, 0.00, 0.02, new double[]{-84, 0, -26}, Ghost.SUPPORT));
        l.add(new CaptureMode("gun_fire", "枪", "开火", "扣扳机瞬间向前顶一下，随后回落；一枪一段。",
                "gun_fire", Map.DIRECT, "rightArm", new double[]{-90, 0, 4}, false, true,
                0.10, 0.02, 0.05, 0.02, new double[]{-84, 0, -26}, Ghost.RECOIL));
        l.add(new CaptureMode("gun_reload", "枪", "换弹", "主手握枪不动，副手自动生成卸弹匣→上膛→拍回。",
                "gun_reload", Map.DIRECT, "rightArm", new double[]{-75, 0, 10}, false, true,
                0.02, 0.03, 0.02, 0.03, new double[]{-40, 0, -18}, Ghost.RELOAD));

        // ---------------- 物品（手机模拟角色手里的物品）
        l.add(new CaptureMode("item_take_out", "物品", "拿出物品", "手机模拟角色手里的物品：从腰侧抬到身前，物品会从无到有出现。",
                "item_take_out", Map.DIRECT, "item", new double[]{0, 0, 0}, false, true,
                0.02, 0.06, 0.02, 0.04, new double[]{0, 0, 0}, Ghost.DRAW));
        l.add(new CaptureMode("item_put_away", "物品", "收起物品", "手机模拟角色手里的物品：从身前沿原路收回腰侧，物品随之消失。",
                "item_put_away", Map.DIRECT, "item", new double[]{0, 0, 0}, false, true,
                0.02, 0.06, 0.02, 0.04, new double[]{0, 0, 0}, Ghost.PUT_AWAY));
        l.add(new CaptureMode("item_throw", "物品", "丢出物品", "手机模拟角色手里的物品：后摆—前甩—出手，出手后物品飞出去。",
                "item_throw", Map.DIRECT, "item", new double[]{0, 0, 0}, false, false,
                0.02, 0.06, 0.02, 0.06, new double[]{0, 0, 0}, Ghost.THROW));
        l.add(new CaptureMode("item_use", "物品", "使用物品", "手机模拟角色手里的物品：做挥动 / 点按 / 抖动。",
                "item_use", Map.DIRECT, "rightArm", new double[]{-72, 0, 4}, true, false,
                0.04, 0.10, 0.03, 0.08, new double[]{0, 0, 0}, Ghost.SUPPORT));
        l.add(new CaptureMode("item_swing", "物品", "挥舞物品", "手机模拟角色手里的物品：大幅挥动，手机朝向就是物品朝向。",
                "item_swing", Map.DIRECT, "rightArm", new double[]{-60, 0, 6}, true, false,
                0.08, 0.18, 0.05, 0.12, new double[]{0, 0, 0}, Ghost.SUPPORT));

        // ---------------- 弓弩
        l.add(new CaptureMode("bow_draw", "弓弩", "拉弓", "左臂前伸持弓，右手向后拉弦；保持拉满。",
                "bow_draw", Map.DIRECT, "rightArm", new double[]{-95, 0, 8}, true, false,
                0.02, 0.06, 0.02, 0.10, new double[]{-88, 0, -4}, Ghost.SUPPORT));
        l.add(new CaptureMode("bow_shoot", "弓弩", "射箭", "拉满后松手：右臂向前弹回。",
                "bow_shoot", Map.DIRECT, "rightArm", new double[]{-95, 0, 8}, false, true,
                0.08, 0.10, 0.04, 0.10, new double[]{-88, 0, -4}, Ghost.SUPPORT));

        // ---------------- 通用动作
        l.add(new CaptureMode("throw", "通用", "投掷", "像扔雪球 / 手雷：后摆—前甩—出手。",
                "throw", Map.DIRECT, "rightArm", new double[]{-75, 0, 6}, false, true,
                0.10, 0.20, 0.05, 0.12, new double[]{0, 0, 0}, Ghost.NONE));
        l.add(new CaptureMode("cast", "通用", "施法", "抬手画圈或前推，副手可辅助。",
                "cast", Map.DIRECT, "rightArm", new double[]{-85, 0, 10}, true, false,
                0.03, 0.08, 0.02, 0.08, new double[]{-60, 0, -20}, Ghost.SUPPORT));
        l.add(new CaptureMode("wave", "通用", "挥手", "把手机举到肩上方，左右摆动。",
                "wave", Map.DIRECT, "rightArm", new double[]{-130, 0, 0}, true, false,
                0.02, 0.05, 0.02, 0.16, new double[]{0, 0, 0}, Ghost.NONE));
        l.add(new CaptureMode("mine", "通用", "挖掘", "连续下砸，副手扶住。",
                "mine", Map.DIRECT, "rightArm", new double[]{-70, 0, 6}, true, false,
                0.06, 0.08, 0.03, 0.06, new double[]{-65, 0, -16}, Ghost.SUPPORT));
        l.add(new CaptureMode("shield", "通用", "举盾", "手机在左手：盾牌挡在身前，保持。",
                "shield", Map.DIRECT, "leftArm", new double[]{-80, 0, -8}, true, false,
                0.02, 0.04, 0.02, 0.04, new double[]{0, 0, 0}, Ghost.NONE));
        l.add(new CaptureMode("eat", "通用", "进食", "手把食物送到嘴边再放下。",
                "eat", Map.DIRECT, "rightArm", new double[]{-70, 0, 10}, true, false,
                0.02, 0.04, 0.02, 0.06, new double[]{0, 0, 0}, Ghost.NONE));
        l.add(new CaptureMode("drink", "通用", "喝药", "抬手仰头：头会跟随主手轻微抬起。",
                "drink", Map.DIRECT, "rightArm", new double[]{-95, 0, 10}, true, false,
                0.02, 0.04, -0.10, 0.06, new double[]{0, 0, 0}, Ghost.NONE));
        l.add(new CaptureMode("fish", "通用", "钓鱼", "持竿前伸，小幅度抖竿。",
                "fish", Map.DIRECT, "rightArm", new double[]{-60, 0, 6}, true, false,
                0.02, 0.05, 0.02, 0.06, new double[]{0, 0, 0}, Ghost.NONE));
        l.add(new CaptureMode("hit", "通用", "受击", "身体后仰一下：主手随之后甩。",
                "hit", Map.DIRECT, "rightArm", new double[]{-20, 0, 6}, false, true,
                0.20, 0.06, 0.12, 0.04, new double[]{0, 0, 0}, Ghost.RECOIL));
        l.add(new CaptureMode("death", "通用", "倒地", "手机平放模拟躯干：向后倒到底。",
                "death", Map.DIRECT, "body", new double[]{-88, 0, 0}, false, true,
                0, 0, 0, 0, new double[]{0, 0, 0}, Ghost.NONE));
        return l;
    }

    public static CaptureMode byKey(String key) {
        for (CaptureMode m : all()) {
            if (m.key.equals(key)) return m;
        }
        return free();
    }
}
