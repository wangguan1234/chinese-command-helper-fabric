package cn.wangguan.commandhelper.model;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record CommandSpec(String id, String category, String title, String description, String keywords,
                          String template, List<FieldSpec> fields, String warning) {
    public CommandSpec { fields = List.copyOf(fields); }
    public String root() { return template.split(" ", 2)[0]; }
    public Map<String, String> defaults() {
        Map<String, String> result = new LinkedHashMap<>();
        for (FieldSpec field : fields) result.put(field.key(), field.initial());
        return result;
    }
    public String build(Map<String, String> values) {
        String result = template;
        for (FieldSpec field : fields) {
            result = result.replace("{" + field.key() + "}", field.validate(values.get(field.key())));
        }
        if (result.length() > 256 || result.contains("{") || result.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("指令太长或参数不完整，请检查填写内容");
        }
        return result;
    }
    public boolean matches(String query) {
        String haystack = (title + " " + description + " " + keywords + " " + template + " " + category).toLowerCase(java.util.Locale.ROOT);
        return java.util.Arrays.stream(query.strip().toLowerCase(java.util.Locale.ROOT).split("\\s+"))
            .allMatch(haystack::contains);
    }
}
