#version 120

// WoD Betweenlands Backport, "Them" (simulacrum effect): the picture wavers and breaks up while the figures from the fog
// come close. After the Dimensional Doors Monolith gaze effect, weaker and without its red: a slow warp of the image,
// torn bands, jumping blocks, split colors and static in short bursts, and darker, greyer edges that breathe.

uniform sampler2D DiffuseSampler;

varying vec2 texCoord;

uniform vec2 OutSize;
uniform float Intensity;
uniform float Pulse;
uniform float Clock;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

void main() {
    vec2 uv = texCoord;
    float frame = floor(Clock * 20.0);
    vec2 centered = texCoord - 0.5;

    // A slow warp, always there
    uv += vec2(sin(uv.y * 9.0 + Clock * 1.7), cos(uv.x * 7.0 + Clock * 1.3)) * 0.004 * Intensity;

    // Some frames glitch, more of them the stronger it gets
    float burst = step(1.0 - (0.03 + 0.15 * Intensity), hash(vec2(frame, 1.7))) * Intensity;

    // Torn bands slide sideways
    float row = floor(uv.y * 28.0 + hash(vec2(frame, 3.1)) * 4.0);
    float torn = step(0.8, hash(vec2(row, frame)));
    uv.x += torn * (hash(vec2(row, frame + 9.0)) - 0.5) * 0.07 * burst;

    // Blocks of the picture jump
    vec2 cell = floor(uv * vec2(24.0, 14.0));
    float jumps = step(0.93, hash(cell + vec2(frame * 0.37, frame)));
    uv += jumps * burst * (vec2(hash(cell + 5.0 + frame), hash(cell + 7.0 + frame)) - 0.5) * 0.05;

    // The colors split apart, most at the edges
    float split = (0.002 * length(centered) * 2.0 + 0.006 * burst) * Intensity;
    vec3 color = vec3(
        texture2D(DiffuseSampler, uv + vec2(split, 0.0)).r,
        texture2D(DiffuseSampler, uv).g,
        texture2D(DiffuseSampler, uv - vec2(split, 0.0)).b);

    // Darker, greyer edges, breathing
    float edge = smoothstep(0.6, 1.4, length(centered * 2.0));
    float dark = edge * Intensity * (0.45 + 0.55 * Pulse) * 0.6;
    float grey = dot(color, vec3(0.299, 0.587, 0.114));
    color = mix(color, vec3(grey) * 0.25, dark);

    // Static, faint always, thicker in bursts
    float grain = hash(texCoord * OutSize + vec2(frame * 13.0, frame * 7.0));
    color += (grain - 0.5) * (0.02 + 0.08 * burst) * Intensity;

    gl_FragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
