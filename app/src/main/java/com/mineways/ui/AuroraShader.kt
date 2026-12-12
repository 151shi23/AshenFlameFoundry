package com.mineways.ui

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope

/**
 * 极光天幕：API 33+ 走 AGSL 单 pass，低版本返回 null 由渐变路径接手。
 *
 * 对外只暴露 [AuroraLayer] 接口。调用方（AuroraField）不出现 RuntimeShader 这个类型，
 * 避免低版本在类校验阶段因为找不到 API 33 的类而崩 —— 这类 VerifyError 在
 * minSdk 26 的工程里是真实风险，不是洁癖。
 */
internal interface AuroraLayer {
    fun draw(scope: DrawScope, timeSec: Float, cold: Color, warm: Color)
}

internal fun auroraSupported(): Boolean = Build.VERSION.SDK_INT >= 33

internal fun createAuroraLayer(): AuroraLayer? {
    if (!auroraSupported()) {
        return null
    }
    return try {
        AuroraLayer33()
    } catch (t: Throwable) {
        null
    }
}

/**
 * AGSL 源码。单 pass 做「帘幕 + 竖向光丝 + 星点」三件事，只输出光，不画夜空底色。
 *
 * 帘幕 = 基线衰减 × 竖向噪声丝：
 *  ridge 用低频 sin 做整体摆动、fbm 做不规则弯曲；
 *  exp(-|y-ridge|*7) 控制上缘柔和，smoothstep 把基线以下切掉；
 *  noise(x*120) 给帘幕丝的质感。
 */
private const val AURORA_AGSL = """
uniform float2 uSize;
uniform float uTime;
uniform float uIntensity;
uniform float3 uCold;
uniform float3 uWarm;

float hash21(float2 p) {
    p = fract(p * float2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise2(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float2 u = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + float2(1.0, 0.0));
    float c = hash21(i + float2(0.0, 1.0));
    float d = hash21(i + float2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float fbm(float2 p) {
    float v = 0.0;
    float amp = 0.5;
    float2x2 rot = float2x2(0.80, 0.60, -0.60, 0.80);
    for (int i = 0; i < 4; i++) {
        v += amp * noise2(p);
        p = rot * p * 2.0;
        amp *= 0.5;
    }
    return v;
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / uSize;
    float t = uTime;

    // 主帘幕
    float ridge = 0.58
                + 0.10 * sin(uv.x * 5.0 + t * 0.18)
                + 0.05 * fbm(float2(uv.x * 6.0, t * 0.08));
    float curtain = exp(-abs(uv.y - ridge) * 7.0)
                  * smoothstep(ridge - 0.03, ridge + 0.10, uv.y);

    // 第二层：压在下半屏，避免「只有上半截有光」
    float ridge2 = 0.90
                 + 0.04 * sin(uv.x * 3.0 - t * 0.12)
                 + 0.03 * fbm(float2(uv.x * 9.0 + 7.0, t * 0.06));
    float curtain2 = exp(-abs(uv.y - ridge2) * 12.0) * 0.42;

    float strands = 0.5 + 0.5 * noise2(float2(uv.x * 120.0, t * 0.25));
    float total = curtain + curtain2;

    float band = clamp((uv.y - ridge) * 2.4 + 0.35, 0.0, 1.0);
    float3 aurora = mix(uCold, uWarm, band);

    float star = step(0.9975, hash21(floor(fragCoord * 0.5)));
    float twinkle = 0.55 + 0.45 * sin(t * 1.6 + hash21(floor(fragCoord)) * 30.0);
    float starA = star * twinkle * 0.75;

    // 全屏极弱底光：让最底部也不是纯黑
    float haze = 0.035 * (1.0 - uv.y);

    float3 col = aurora * (total * strands) + uCold * haze + float3(starA);
    float a = clamp((total * strands + haze) * uIntensity + starA, 0.0, 1.0);
    return half4(col, a);
}
"""

@RequiresApi(33)
private class AuroraLayer33 : AuroraLayer {

    private val shader = RuntimeShader(AURORA_AGSL)
    private val brush = ShaderBrush(shader)

    override fun draw(scope: DrawScope, timeSec: Float, cold: Color, warm: Color) {
        shader.setFloatUniform("uSize", scope.size.width, scope.size.height)
        shader.setFloatUniform("uTime", timeSec)
        shader.setFloatUniform("uIntensity", 0.55f)
        shader.setFloatUniform("uCold", cold.red, cold.green, cold.blue)
        shader.setFloatUniform("uWarm", warm.red, warm.green, warm.blue)
        scope.drawRect(brush = brush, size = scope.size)
    }
}
