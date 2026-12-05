#version 330

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};
layout(std140) uniform Projection {
    mat4 ProjMat;
};

in vec3 Position;
in vec4 Color;
in ivec2 UV1;
in ivec2 UV2;

out vec4 vertexColor;

// UV1 = box block x, z and UV2.x = box block y, relative to the mesh origin; boxes within 10 blocks of the camera collapse
void main() {
    vec3 centre = vec3(UV1.x, UV2.x, UV1.y) + 0.5;
    vec3 viewCentre = (ModelViewMat * vec4(centre, 1.0)).xyz;
    if (dot(viewCentre, viewCentre) <= 100.0) {
        gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
    } else {
        gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    }

    vertexColor = Color;
}
