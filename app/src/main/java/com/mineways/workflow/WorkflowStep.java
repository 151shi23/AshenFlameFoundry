package com.mineways.workflow;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** A saved workflow contains ordered steps and their settings, independent of the input files. */
final class WorkflowStep {
    static final int MAX_STEPS = 24;

    enum Kind {
        FILTER("按类型筛选", "只保留选择的文件类型", "图片", "模型与材质", "文档与数据", "音视频"),
        IMAGE("转换图片", "转换静态图片；动画图只保留首帧，其他文件原样保留", "WebP", "PNG", "JPEG"),
        MODEL("模型转 OBJ", "转换 GLB、STL、PLY；其他文件原样保留。材质效果取决于原文件", "OBJ"),
        RESIZE("缩小图片", "等比缩小到最长边上限，缩过的图片输出 PNG；不放大小图", "640 px", "1280 px", "1920 px", "2560 px"),
        RENAME("文件编号", "在普通文件名加上顺序编号，跳过模型、材质和已生成的模型目录", "001-原名", "素材-001-原名"),
        INVENTORY("生成文件清单", "把当前步骤的文件名和字节数写入 ZIP 中的清单", "TSV"),
        P3D("P3D 工程工具", "批量处理 Prisma3D 的 .prisma 工程；可以导出模型或转换工程版本",
                "OBJ / MTL / 贴图", "Blockbench 静态版", "Blockbench 骨骼版", "Prisma3D 3.0 → 2.0"),
        WORLD("存档转换", "在 Java 与基岩版之间转换 ZIP / .mcworld 存档，按选定版本导出",
                "Java 1.21.4", "基岩版 1.21.60", "Java 1.20.4", "基岩版 1.20.80");

        final String title;
        final String description;
        final String[] options;

        Kind(String title, String description, String... options) {
            this.title = title;
            this.description = description;
            this.options = options;
        }

    }

    final Kind kind;
    final int option;
    final int quality;

    WorkflowStep(Kind kind, int option, int quality) {
        if (option < 0 || option >= kind.options.length || quality < 1 || quality > 100) {
            throw new IllegalArgumentException("无效的步骤参数");
        }
        this.kind = kind;
        this.option = option;
        this.quality = quality;
    }

    static WorkflowStep defaults(Kind kind) {
        return new WorkflowStep(kind, 0, 90);
    }

    String imageExtension() {
        return option == 0 ? "webp" : option == 1 ? "png" : "jpg";
    }

    String worldFormat() {
        switch (option) {
            case 0: return "JAVA_1_21_4";
            case 1: return "BEDROCK_R21_60";
            case 2: return "JAVA_1_20_4";
            case 3: return "BEDROCK_R20_80";
            default: throw new IllegalArgumentException("无效的目标存档版本");
        }
    }

    static JSONArray encode(List<WorkflowStep> steps) throws JSONException {
        JSONArray array = new JSONArray();
        for (WorkflowStep step : steps) {
            array.put(new JSONObject().put("kind", step.kind.name())
                    .put("option", step.option).put("quality", step.quality));
        }
        return array;
    }

    static List<WorkflowStep> decode(JSONArray array) throws JSONException {
        if (array.length() > MAX_STEPS) {
            throw new JSONException("操作步骤过多");
        }
        List<WorkflowStep> steps = new ArrayList<>();
        for (int index = 0; index < array.length(); index++) {
            JSONObject entry = array.getJSONObject(index);
            steps.add(new WorkflowStep(Kind.valueOf(entry.getString("kind")),
                    entry.getInt("option"), entry.optInt("quality", 90)));
        }
        return steps;
    }
}
