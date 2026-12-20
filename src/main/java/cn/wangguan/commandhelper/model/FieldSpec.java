package cn.wangguan.commandhelper.model;

import java.util.List;

public record FieldSpec(String key, String label, String hint, Kind kind, String initial,
                        long min, long max, List<Option> options) {
    public enum Kind { PLAYER, PLAYER_NAME, INTEGER, EFFECT_LEVEL, POSITION, BLOCK_POSITION, ITEM, BLOCK, EFFECT, ENTITY, CHOICE, MESSAGE }
    public record Option(String value, String label) {}

    public FieldSpec {
        options = List.copyOf(options);
    }

    public String validate(String input) {
        String value = input == null ? "" : input.strip();
        if (value.isEmpty()) throw invalid("还没有填写");
        if (value.length() > 160 || value.codePoints().anyMatch(Character::isISOControl)) {
            throw invalid("不能包含换行或控制字符");
        }
        switch (kind) {
            case PLAYER, PLAYER_NAME -> {
                if (!(kind == Kind.PLAYER && value.equals("@s")) && !value.matches("[A-Za-z0-9_]{1,16}")) {
                    throw invalid("请点“选择”挑选玩家，或填写游戏名");
                }
            }
            case INTEGER, EFFECT_LEVEL -> {
                try {
                    long number = Long.parseLong(value);
                    if (number < min || number > max) throw invalid("请填 " + min + " 到 " + max + " 的整数");
                } catch (NumberFormatException e) { throw invalid("请填写整数"); }
            }
            case ITEM, BLOCK, EFFECT, ENTITY -> {
                if (!value.matches("(?:[a-z0-9_.-]+:)?[a-z0-9_./-]+")) {
                    throw invalid("请点“选择”挑选，或填写正确的物品/方块 ID");
                }
                if (!value.contains(":")) value = "minecraft:" + value;
            }
            case CHOICE -> {
                boolean found=false;
                for(Option option:options) if(option.value().equals(value)) found=true;
                if (!found) throw invalid("请从按钮中选择");
            }
            case POSITION, BLOCK_POSITION -> {
                String[] xyz = value.split(" +");
                if (xyz.length != 3) throw invalid("要填 3 个坐标，用空格分开，例如 100 64 200");
                boolean local = xyz[0].startsWith("^");
                for (String part : xyz) {
                    if (part.startsWith("^") != local) throw invalid("不能混合 ^ 坐标和普通坐标");
                    String regex = kind == Kind.BLOCK_POSITION && !local
                        ? "[~]?-?[0-9]*" : "[~^]?-?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)?";
                    if (!part.matches(regex) || part.equals("-") || part.equals("~-") || part.equals("^-")) {
                        throw invalid("坐标格式不正确，请点“现场取点”自动填写");
                    }
                    String number = part.replace("~", "").replace("^", "");
                    if (!number.isEmpty() && Math.abs(Double.parseDouble(number)) > 30_000_000) {
                        throw invalid("坐标超出世界范围");
                    }
                }
                value = String.join(" ", xyz);
            }
            case MESSAGE -> { if (value.length() > 100) throw invalid("最多写 100 个字符"); }
        }
        if (kind == Kind.EFFECT_LEVEL) value = Integer.toString(Integer.parseInt(value) - 1);
        return value;
    }

    private IllegalArgumentException invalid(String message) {
        return new IllegalArgumentException(label + "：" + message);
    }

    public boolean hasPicker() {
        return switch (kind) {
            case PLAYER, PLAYER_NAME, ITEM, BLOCK, EFFECT, ENTITY -> true;
            default -> false;
        };
    }
}
