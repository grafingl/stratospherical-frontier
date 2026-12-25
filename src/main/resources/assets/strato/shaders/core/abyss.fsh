#version 150
uniform sampler2D SceneDepth;
uniform sampler2D NoiseMap;
uniform mat4 InverseView;
uniform vec3 Eye;
uniform vec4 Flow; // drift, density, upper elevation, ray steps
uniform vec4 Light; // sky colour and daylight
uniform float Demo;
uniform float ClearRadius; // Local first-person view only, in blocks.
in vec2 uv;
out vec4 fragColor;

// One filtered lookup yields the lower and upper slices of a 3D noise lattice.
float stratoCloudNoise(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f*f*(3.0-2.0*f);
    vec2 st = i.xz + f.xz + vec2(37.,17.)*i.y;
    vec2 v = textureLod(NoiseMap,(st+.5)/256.,0.).rg;
    return mix(v.r,v.g,f.y);
}

float field(vec3 p) {
    vec3 q = p * vec3(.014,.028,.014);
    q.xz -= Flow.x * vec2(.014,.004);
    float broad = stratoCloudNoise(q);
    q.xz = mat2(.8,.6,-.6,.8)*q.xz;
    float fold = stratoCloudNoise(q*2.35 + vec3(0.,Flow.x*.003,0.));
    float fine = stratoCloudNoise(q*5.45 + vec3(fold,0.,Flow.x*.009));
    float h = (p.y-Flow.z)/58.;
    float mass = broad*.53 + fold*.30 + fine*.17 - .54 - h*.47;
    return smoothstep(-.095,.19,mass) * smoothstep(-1.75,-.91,h) * (1.-smoothstep(.15,.83,h));
}

void main() {
    vec3 dir;
    float stop;
    vec3 sky = mix(vec3(.67,.81,.97),vec3(.29,.54,.88),uv.y);
    if (Demo > .5) {
        dir = normalize(vec3((uv.x-.5)*1.32,uv.y*.85-1.10,-1.));
        stop = 660.;
        // The same terraced silhouettes appear on both sides of the comparison.
        for(int i=0;i<5;i++){
            float a = float(i);
            vec2 d = uv - vec2(.06+.22*a,.47+.26*sin(2.7*a+.45));
            float r = .15+.035*cos(a*3.);
            float u = floor(abs(d.x)*95.)/95./r;
            float v = floor(d.y*95.)/95.;
            if (u<1. && v < .055*(1.-u*u) && v > -.22*(1.-u)+.009*sin(d.x*137.)) {
                stop = Demo>1.5 ? 5.+a*3. : 82.+a*28.;
                sky = v>-.01 ? vec3(.32,.54,.28) : vec3(.22,.25,.31)+.032*sin(floor(d.x*85.));
                sky = mix(sky,vec3(.68,.81,.94),.065*a);
            }
        }
    } else {
        float depth = texture(SceneDepth,uv).r;
        vec4 end = InverseView*vec4(uv*2.-1.,depth*2.-1.,1.);
        vec3 delta = end.xyz / end.w;
        dir = normalize(delta);
        stop = depth >= .9999999 ? 950. : length(delta);
    }
    float dy = abs(dir.y)<.00001 ? .00001 : dir.y;
    vec2 hit = (vec2(-102.,49.)+Flow.z-Eye.y)/dy;
    float nearD = max(0.,min(hit.x,hit.y));
    // Skip the clear part of the ray. Geometry inside it receives no fog.
    nearD = max(nearD,ClearRadius);
    float farD = min(min(950.,stop),max(hit.x,hit.y));
    float trans = 1.;
    vec3 sum = vec3(0.);
    if (farD > nearD && Flow.y > 0.) {
        float stepSize = min((farD-nearD)/Flow.w,15.);
        float jitter = fract(52.982*.01 + 52.982*fract(dot(gl_FragCoord.xy,vec2(.06711056,.00583715))));
        vec3 shadow = mix(vec3(.055,.078,.135),Light.rgb*vec3(.59,.68,.82),Light.a);
        vec3 bright = mix(vec3(.20,.26,.39),vec3(1.,.98,.935),Light.a);
        for(int i=0;i<48;i++) {
            if (float(i)>=Flow.w || trans<.008) break;
            float travel = nearD+(float(i)+jitter)*stepSize;
            vec3 p = Eye+dir*travel;
            float rho = field(p);
            if (ClearRadius>0.) rho *= smoothstep(ClearRadius,ClearRadius+8.,travel);
            if (rho<.001) continue;
            float sun = field(p+vec3(6.,10.,-3.));
            float lighting = clamp(.35+.57*(rho-sun)+.28*(p.y-Flow.z)/50.,.05,1.);
            vec3 tint = mix(shadow,bright,lighting);
            float absorb = 1.-exp(-.058*rho*Flow.y*stepSize);
            sum += trans*absorb*tint;
            trans *= 1.-absorb;
        }
    }
    fragColor = Demo>.5 ? vec4(sum+trans*sky,1.) : vec4(sum/max(.0001,1.-trans),1.-trans);
}
