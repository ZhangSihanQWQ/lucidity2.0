package ml.mypals.lucidity.features.visualizers.trajectory;

//? if <26.2 {
import ml.mypals.ryansrenderingkit.builders.vertexBuilders.VertexBuilder;
import ml.mypals.ryansrenderingkit.render.RenderLayer;
import ml.mypals.ryansrenderingkit.shape.RenderHint;
import ml.mypals.ryansrenderingkit.shape.line.StripLineShape;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/** A depth-tested ribbon with a one-pixel alpha ramp on each side. */
final class SmoothTrajectoryLine extends StripLineShape {
    private static final float NEAR = 0.05F;
    private final List<Vector3f> projected = new ArrayList<>();
    private final List<Vector3f> stroke = new ArrayList<>();
    private final Matrix4f viewModel = new Matrix4f();
    private final Matrix4f inverse = new Matrix4f();
    private float scaleX, scaleY;

    SmoothTrajectoryLine(List<Vec3> points, float width, Color color) {
        super(RenderHint.DYNAMIC, ignored -> {}, points, width, color, false);
    }

    @Override
    public RenderLayer renderLayer() {
        return RenderLayer.TRIANGLES;
    }

    @Override
    protected void drawInternal(VertexBuilder builder) {
        var frame = Minecraft.getInstance().gameRenderer.getGameRenderState();
        var camera = frame.levelRenderState.cameraRenderState;
        scaleX = frame.windowRenderState.width * 0.5F * camera.projectionMatrix.m00();
        scaleY = frame.windowRenderState.height * 0.5F * camera.projectionMatrix.m11();
        if (scaleX <= 0 || scaleY <= 0) return;
        viewModel.set(camera.viewRotationMatrix).mul(builder.getPositionMatrix());
        viewModel.invertAffine(inverse);

        // Clip in view space before dividing by depth. Never join two runs across the camera.
        projected.clear();
        Vector3f previous = null;
        for (Vec3 point : getModelVertexes()) {
            Vector3f current = viewModel.transformPosition(point.toVector3f());
            if (previous != null && (previous.z <= -NEAR) != (current.z <= -NEAR)) {
                float t = (-NEAR - previous.z) / (current.z - previous.z);
                project(previous.lerp(current, t, new Vector3f()));
                if (current.z > -NEAR) {
                    drawRun(builder);
                    projected.clear();
                }
            }
            if (current.z <= -NEAR) project(current);
            previous = current;
        }
        drawRun(builder);
    }

    private void project(Vector3f view) {
        // Screen coordinates in physical pixels, with reciprocal depth for perspective interpolation.
        float invDepth = -1 / view.z;
        Vector3f pixel = new Vector3f(view.x * scaleX * invDepth, view.y * scaleY * invDepth, invDepth);
        if (projected.isEmpty() || distance(projected.getLast(), pixel) > 0.01F) projected.add(pixel);
    }

    private static float distance(Vector3f a, Vector3f b) {
        return Vector2f.distance(a.x, a.y, b.x, b.y);
    }

    private void drawRun(VertexBuilder builder) {
        if (projected.size() < 2) return;
        stroke.clear();
        stroke.add(projected.getFirst());
        // Round visible bends locally. Keep the final tick and contact exactly where the simulation put them.
        for (int i = 1; i < projected.size() - 1; i++) {
            Vector3f a = projected.get(i - 1), b = projected.get(i), c = projected.get(i + 1);
            float before = distance(a, b), after = distance(b, c);
            float radius = Math.min(20, Math.min(before, after) * 0.45F);
            if (i == projected.size() - 2 || radius < 1) {
                append(b);
                continue;
            }
            Vector3f start = b.lerp(a, radius / before, new Vector3f());
            Vector3f end = b.lerp(c, radius / after, new Vector3f());
            // Tessellate a quadratic Bézier only when its curvature is visible at this zoom.
            float bend = Vector2f.length(start.x + end.x - 2 * b.x, start.y + end.y - 2 * b.y) * 0.25F;
            if (bend < 0.1F) {
                append(b);
                continue;
            }
            int steps = (int) Math.ceil(Math.sqrt(bend / 0.1F));
            append(start);
            for (int j = 1; j < steps; j++) {
                float t = (float) j / steps;
                append(start.mul((1 - t) * (1 - t), new Vector3f()).fma(2 * t * (1 - t), b).fma(t * t, end));
            }
            append(end);
        }
        append(projected.getLast());
        drawRibbon(builder);
    }

    private void append(Vector3f point) {
        // RRK interpolates alpha in perspective. Subdivide steep depth changes near the
        // hand so the two sides of the stroke have the same apparent pixel coverage.
        Vector3f from = stroke.getLast();
        float ratio = Math.max(from.z, point.z) / Math.min(from.z, point.z);
        int steps = Math.min(32, (int) Math.ceil((ratio - 1) * 4));
        for (int i = 1; i < steps; i++) {
            stroke.add(from.lerp(point, (float) i / steps, new Vector3f()));
        }
        stroke.add(point);
    }

    private void drawRibbon(VertexBuilder builder) {
        Color ink = getBaseColor();
        Color clear = new Color(ink.getRed(), ink.getGreen(), ink.getBlue(), 0);
        float half = getLineWidth(true) * 0.5F;
        float outer = half + 0.5F, inner = Math.max(0, half - 0.5F);
        Vector3f[] prev = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
        Vector3f[] next = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
        Vector2f normal = new Vector2f(), prior = new Vector2f();
        for (int i = 0; i < stroke.size(); i++) {
            Vector3f p = stroke.get(i);
            if (i + 1 < stroke.size()) {
                Vector3f q = stroke.get(i + 1);
                normal.set(p.y - q.y, q.x - p.x);
                if (normal.lengthSquared() < 1.0E-8F) continue;
                normal.normalize();
            }
            if (i == 0) prior.set(normal);
            // Share each cross section between consecutive segments. Limit miters at sharp turns.
            float denom = Math.max(0.5F, 1 + prior.dot(normal));
            float nx = (normal.x + prior.x) / denom, ny = (normal.y + prior.y) / denom;
            prior.set(normal);
            offset(p, nx, ny, -outer, next[0]);
            offset(p, nx, ny, -inner, next[1]);
            offset(p, nx, ny, inner, next[2]);
            offset(p, nx, ny, outer, next[3]);
            if (i > 0) {
                quad(builder, prev, next, 0, clear, ink);
                quad(builder, prev, next, 1, ink, ink);
                quad(builder, prev, next, 2, ink, clear);
            }
            Vector3f[] swap = prev;
            prev = next;
            next = swap;
        }
    }

    private void offset(Vector3f pixel, float nx, float ny, float amount, Vector3f out) {
        float depth = 1 / pixel.z;
        inverse.transformPosition((pixel.x + nx * amount) * depth / scaleX,
                (pixel.y + ny * amount) * depth / scaleY, -depth, out);
    }

    private static void quad(VertexBuilder builder, Vector3f[] a, Vector3f[] b, int i, Color left, Color right) {
        builder.putVertex(a[i], left);
        builder.putVertex(b[i], left);
        builder.putVertex(b[i + 1], right);
        builder.putVertex(a[i], left);
        builder.putVertex(b[i + 1], right);
        builder.putVertex(a[i + 1], right);
    }
}
//?}
