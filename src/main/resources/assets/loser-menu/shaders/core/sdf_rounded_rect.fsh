#version 330

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

in vec4 vertexColor;
in vec2 localPos;
flat in vec2 halfSize;
flat in vec2 shapeParams;

out vec4 fragColor;

float sdRoundedBox(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + vec2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

void main() {
    float radius = min(shapeParams.x, min(halfSize.x, halfSize.y));
    float modeParam = shapeParams.y;
    float dist = sdRoundedBox(localPos, halfSize, radius);
    float aa = max(fwidth(dist), 0.0001);

    float coverage;
    if (modeParam > 0.0) {
        // Anti-aliased hairline border of thickness modeParam (in GUI px)
        float outer = 1.0 - smoothstep(-aa * 0.5, aa * 0.5, dist);
        float inner = smoothstep(-modeParam - aa * 0.5, -modeParam + aa * 0.5, dist);
        coverage = outer * inner;
    } else if (modeParam < 0.0) {
        // Smooth soft shadow / outer glow with feather = -modeParam (in GUI px)
        float t = 1.0 - smoothstep(-aa * 0.5, -modeParam, dist);
        coverage = t * t;
    } else {
        // Anti-aliased filled rounded rectangle
        coverage = 1.0 - smoothstep(-aa * 0.5, aa * 0.5, dist);
    }

    vec4 color = vertexColor * ColorModulator;
    color.a *= coverage;
    if (color.a <= 0.001) {
        discard;
    }
    fragColor = color;
}
