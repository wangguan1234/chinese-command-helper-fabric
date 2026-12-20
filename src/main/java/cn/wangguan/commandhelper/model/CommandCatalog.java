package cn.wangguan.commandhelper.model;

import java.util.ArrayList;
import java.util.List;

import static cn.wangguan.commandhelper.model.FieldSpec.Kind.*;

public final class CommandCatalog {
    public static final List<CommandSpec> ALL = create();
    public static CommandSpec find(String id) {
        return ALL.stream().filter(spec -> spec.id().equals(id)).findFirst().orElse(null);
    }
    public static List<String> categories() {
        List<String> result = new ArrayList<>(List.of("全部"));
        ALL.stream().map(CommandSpec::category).distinct().forEach(result::add);
        return List.copyOf(result);
    }
    private static List<CommandSpec> create() {
        List<CommandSpec> list = new ArrayList<>();
        add(list,"day","时间天气","变成白天","把时间调到早晨，不会锁住时间。","白日 太阳 天亮","time set day");
        add(list,"night","时间天气","变成夜晚","把时间调到晚上。","黑夜 月亮","time set night");
        add(list,"noon","时间天气","调到正午","把太阳调到头顶。","中午","time set noon");
        add(list,"clear_weather","时间天气","停止下雨","把天气改为晴天。","晴天 雨停 天气","weather clear");
        add(list,"rain","时间天气","开始下雨","把天气改为下雨。","雨天 天气","weather rain");
        add(list,"thunder","时间天气","开始雷雨","把天气改为雷雨，可能出现闪电。","打雷 闪电 天气","weather thunder");
        rule(list,"freeze_time","时间天气","时间不再流动","锁住当前时间；想一直白天，先点“变成白天”。","advance_time",false);
        rule(list,"unfreeze_time","时间天气","恢复昼夜交替","恢复正常的白天和黑夜变化。","advance_time",true);
        rule(list,"freeze_weather","时间天气","天气不再变化","锁住当前天气；想一直晴天，先点“停止下雨”。","advance_weather",false);
        rule(list,"unfreeze_weather","时间天气","恢复天气变化","允许天气自然变化。","advance_weather",true);
        String[] modes={"survival","creative","adventure","spectator"};
        String[] labels={"切到生存模式","切到创造模式","切到冒险模式","切到旁观模式"};
        for(int i=0;i<modes.length;i++) add(list,"mode_"+modes[i],"玩家状态",labels[i],"修改选中玩家的游戏模式。","飞行 模式 gamemode","gamemode "+modes[i]+" {target}",player());
        add(list,"tp_position","传送位置","传送到坐标","把你传送到填写的位置。点“现场取点”可自动填坐标。","tp 坐标 回家","tp @s {pos}",position("pos","目的地坐标"));
        add(list,"tp_player","传送位置","传送到某位玩家","把你传送到选中的在线玩家身边。","tp 找朋友 传送玩家","tp @s {destination}",field("destination","去谁身边","点击选择在线玩家",PLAYER_NAME,"",0,0));
        add(list,"spawnpoint","传送位置","设置我的重生点","把你当前的位置设为你死亡后的重生位置。","复活 重生 出生点","spawnpoint @s ~ ~ ~");
        add(list,"give","物品经验","给玩家物品","先选物品，再填数量；不需要记物品英文名。","获得 钻石 铁镐 面包 背包 give","give {target} {item} {count}",player(),field("item","选择物品","点击右侧“选择”，可搜中文名",ITEM,"minecraft:diamond",0,0),integer("count","数量","1 到 2304",1,2304,"64"));
        add(list,"xp_levels","物品经验","增加经验等级","例如填 5，就是增加 5 级，不是设置为 5 级。","附魔 等级 experience xp","experience add {target} {amount} levels",player(),integer("amount","增加几级","1 到 10000",1,10000,"5"));
        add(list,"xp_points","物品经验","增加经验点数","增加经验条中的经验点，不是直接增加等级。","经验球 experience xp","experience add {target} {amount} points",player(),integer("amount","经验点数","1 到 1000000",1,1000000,"100"));
        add(list,"effect","玩家状态","添加药水效果","选择夜视、速度等效果。效果等级 1 表示 I 级。","夜视 速度 力量 治疗 抗火 药水 effect","effect give {target} {effect} {seconds} {level}",player(),field("effect","药水效果","点“选择”查看中文效果名",EFFECT,"minecraft:night_vision",0,0),integer("seconds","持续几秒","1 到 1000000",1,1000000,"300"),field("level","效果等级","1 是 I 级，2 是 II 级",EFFECT_LEVEL,"1",1,256));
        add(list,"clear_effect","玩家状态","清除药水效果","清除选中玩家身上的所有药水效果。","中毒 缓慢 解除 effect","effect clear {target}",player());
        for (String[] pair : List.of(new String[]{"peaceful","和平"},new String[]{"easy","简单"},new String[]{"normal","普通"},new String[]{"hard","困难"})) {
            add(list,"difficulty_"+pair[0],"世界规则","难度设为"+pair[1],"修改整个世界的难度，服务器上会影响其他玩家。","怪物 难度 difficulty","difficulty "+pair[0]);
        }
        rule(list,"keep_inventory","世界规则","死亡不掉物品","死亡后保留物品和经验，对整个世界生效。","keep_inventory",true);
        rule(list,"drop_inventory","世界规则","恢复死亡掉落","恢复死亡后掉落物品和经验的规则。","keep_inventory",false);
        rule(list,"no_mobs","世界规则","停止自然刷怪","停止自然生成生物，不会清除已经存在的生物。","spawn_mobs",false);
        rule(list,"mobs","世界规则","恢复自然刷怪","恢复生物自然生成。","spawn_mobs",true);
        rule(list,"no_mob_griefing","世界规则","阻止生物破坏方块","例如阻止苦力怕破坏方块，也会影响村民等生物行为。","mob_griefing",false);
        rule(list,"mob_griefing","世界规则","恢复生物方块互动","允许生物按原版规则影响方块。","mob_griefing",true);
        add(list,"summon","生物建筑","生成一只生物","选择生物和生成位置。默认位置是你身边。","召唤 村民 猪 牛 羊 summon","summon {entity} {pos}",field("entity","生成什么生物","点“选择”查看中文生物名",ENTITY,"minecraft:pig",0,0),position("pos","生成位置"));
        CommandSpec fill=new CommandSpec("fill","生物建筑","填充一片方块","选两个角，再选择要放的方块。会覆盖这个长方体内原来的方块。","平地 建筑 清空 fill","fill {pos1} {pos2} {block}",List.of(blockPosition("pos1","第一个角的坐标"),blockPosition("pos2","第二个角的坐标"),field("block","填入什么方块","点“选择”；选空气相当于清除方块",BLOCK,"minecraft:stone",0,0)),"会覆盖区域内方块和箱子等容器，无法用本模组撤销。建议先备份，单次不要超过 32768 格。");
        list.add(fill);
        list.add(new CommandSpec("setblock","生物建筑","放置一个方块","把指定位置替换为选中的方块。","建筑 方块 setblock","setblock {pos} {block}",List.of(blockPosition("pos","放在哪里"),field("block","方块","点“选择”查看中文方块名",BLOCK,"minecraft:stone",0,0)),"会替换该位置原来的方块；若原来是容器，其物品可能丢失。"));
        add(list,"seed","查询帮助","查看世界种子","在聊天栏显示世界种子，服务器可能不允许。","地图 seed","seed");
        add(list,"list","查询帮助","查看在线玩家","在聊天栏列出当前在线玩家。","玩家 人数 list","list");
        add(list,"help","查询帮助","查看服务器指令帮助","让服务器在聊天栏显示它提供的指令帮助。","教程 help","help");
        add(list,"time_query","查询帮助","查看当前游戏时间","查询游戏中的一天进行到什么时间。","几点 time","time query minecraft:day");
        list.add(new CommandSpec("clear_inventory","物品经验","清空我的背包","删除你身上的全部物品。","删除 背包 clear","clear @s",List.of(),"会删除你背包、快捷栏、装备等位置的物品，无法用本模组恢复。"));
        list.add(new CommandSpec("kill_self","玩家状态","让自己死亡","让自己的角色立即死亡。","自杀 重生 kill","kill @s",List.of(),"你会立即死亡，可能掉落物品和经验。请先确认死亡掉落规则。"));
        return List.copyOf(list);
    }
    private static void add(List<CommandSpec> list,String id,String category,String title,String description,String keywords,String template,FieldSpec...fields) {
        list.add(new CommandSpec(id,category,title,description,keywords,template,List.of(fields),""));
    }
    private static void rule(List<CommandSpec> list,String id,String category,String title,String description,String key,boolean value) {
        add(list,id,category,title,description,"规则 gamerule "+key,"gamerule minecraft:"+key+" "+value);
    }
    private static FieldSpec field(String key,String label,String hint,FieldSpec.Kind kind,String initial,long min,long max) {
        return new FieldSpec(key,label,hint,kind,initial,min,max,List.of());
    }
    private static FieldSpec player() { return field("target","对谁生效","默认 @s 就是你自己，点“选择”可以换人",PLAYER,"@s",0,0); }
    private static FieldSpec integer(String key,String label,String hint,long min,long max,String initial) { return field(key,label,hint,INTEGER,initial,min,max); }
    private static FieldSpec position(String key,String label) { return field(key,label,"三个 ~ 表示当前位置；也可以点“现场取点”",POSITION,"~ ~ ~",0,0); }
    private static FieldSpec blockPosition(String key,String label) { return field(key,label,"走到这个角，点“现场取点”即可填写",BLOCK_POSITION,"~ ~ ~",0,0); }
}
