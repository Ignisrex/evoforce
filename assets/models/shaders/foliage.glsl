// Width in screen pixels. Limit the footprint where a blade turns edge-on.
float floraStroke(float distanceUV, float footprint, float width) {
    float d = distanceUV / clamp(footprint, .001, .15);
    return 1. - smoothstep(width - .5, width + .5, d);
}

float bladeTaper(float lengthwise) {
    return smoothstep(.18, .42, lengthwise) * (1. - smoothstep(.62, .9, lengthwise));
}
