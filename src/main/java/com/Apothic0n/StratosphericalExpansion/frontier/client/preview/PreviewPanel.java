package com.Apothic0n.StratosphericalExpansion.frontier.client.preview;

import com.Apothic0n.StratosphericalExpansion.StratosphericalExpansion;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import com.mojang.blaze3d.platform.NativeImage;
import com.Apothic0n.StratosphericalExpansion.frontier.client.LocalEffects;
import com.Apothic0n.StratosphericalExpansion.frontier.client.MenuFeedback;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;

/**
 * The interactive preview: shows the current picture, its scale and the coordinates under the mouse. Dragging
 * moves the view (or turns it in 3D, with the right button moving it), scrolling zooms.
 */
public final class PreviewPanel extends AbstractWidget {
    private static final ResourceLocation TEXTURE_ID = ResourceLocation.fromNamespaceAndPath(StratosphericalExpansion.MODID, "frontier_preview");
    private static final int MAP_SIZE = 192;
    private static final int SECTION_SIZE = 320;
    private static final int MESH_SIZE = 72;
    private static final double MIN_ZOOM = 0.5;
    private static final double MAX_ZOOM = 256;
    private static final int SECTION_LABEL_MIN_WIDTH = 220;
    private static final int[] SCALE_STEPS = {10, 25, 50, 100, 250, 500, 1000, 2500, 5000, 10000, 25000, 50000};

    private final PreviewGenerator generator = new PreviewGenerator();
    @Nullable
    private PreviewWorld world;
    private PreviewMode mode = PreviewMode.TOP;
    private double centerX, centerZ;
    private double blocksPerPixel = 24;
    private int sectionDistance = 6000;
    private boolean autoUpdate = true;
    private boolean stale = true;
    private float yaw = 35, pitch = 35;
    private double spinX,spinY;
    private long impact=-1000;

    private void feedback(MenuFeedback.Cue cue,double tone) {
        MenuFeedback.play(cue,tone);
        impact=net.minecraft.Util.getMillis();
    }
    private long turnTime,frameTime;

    private void coast() {
        var client=Minecraft.getInstance();
        long now=net.minecraft.Util.getMillis();
        double dt=Math.min(.05,Math.max(0,now-frameTime)*.001);
        frameTime=now;
        if (client.mouseHandler.isLeftPressed()) {
            if (now-turnTime>85) spinX=spinY=0;
            return;
        }
        if (now-turnTime>700 || LocalEffects.still()) {
            spinX=spinY=0;
            return;
        }
        double decay=Math.exp(-10*dt);
        yaw+=(float)(spinX*(1-decay)/10);
        pitch=Mth.clamp(pitch+(float)(spinY*(1-decay)/10),-89,89);
        spinX*=decay;
        spinY*=decay;
    }
    private int requestedWidth, requestedHeight;
    @Nullable
    private PreviewImage shown;
    @Nullable
    private DynamicTexture texture;

    public PreviewPanel(int x, int y, int width, int height) {
        super(x, y, width, height, Component.translatable("strato.tab.preview"));
    }

    /** Shows another world; giving the one already shown does nothing. */
    public void setWorld(@Nullable PreviewWorld world) {
        if (world == this.world) {
            return;
        }
        this.world = world;
        stale = true;
        if (autoUpdate) {
            refresh();
        }
    }

    public void setMode(PreviewMode mode) {
        this.mode = mode;
        spinX=spinY=0;
        if (mode == PreviewMode.VIEW_3D && blocksPerPixel > 32) {
            blocksPerPixel = 8;
        }
        refresh();
    }

    public PreviewMode mode() {
        return mode;
    }

    public void setAutoUpdate(boolean autoUpdate) {
        this.autoUpdate = autoUpdate;
        if (autoUpdate && stale) {
            refresh();
        }
    }

    public boolean autoUpdate() {
        return autoUpdate;
    }

    /** Moves the view to a distance from spawn along the x axis; the cut compares that place with the spawn. */
    public void setDistance(int distance) {
        sectionDistance = distance;
        centerX = mode == PreviewMode.SECTION ? 0 : distance;
        centerZ = 0;
        refresh();
    }

    public int distance() {
        return sectionDistance;
    }

    /** Asks for the picture of the current world, view and mode. */
    public void refresh() {
        stale = false;
        requestedWidth = width;
        requestedHeight = height;
        if (world == null || world.terrain() == null) {
            return;
        }
        double aspect = Mth.clamp(width / (double) Math.max(1, height), 0.5, 3);
        int pictureWidth = switch (mode) {
            case TOP -> (int) Math.round(MAP_SIZE * Math.max(1, aspect));
            case SIDE -> (int) Math.round(MAP_SIZE * Math.max(1.5, aspect));
            case SECTION -> SECTION_SIZE;
            case VIEW_3D -> MESH_SIZE;
        };
        int pictureHeight = mode == PreviewMode.TOP ? (int) Math.round(MAP_SIZE * Math.min(1, aspect)) : pictureWidth;
        generator.request(world, new PreviewRequest(mode, centerX, centerZ, blocksPerPixel, pictureWidth, pictureHeight, sectionDistance));
    }

    public void close() {
        generator.close();
        if (texture != null) {
            Minecraft.getInstance().getTextureManager().release(TEXTURE_ID);
            texture = null;
        }
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if ((width != requestedWidth || height != requestedHeight) && autoUpdate && !stale) {
            refresh();
        }
        PreviewImage result = generator.takeResult();
        if (result != null) {
            shown = result;
            if (result.tops() == null) {
                upload(result);
            }
        }
        Font font = Minecraft.getInstance().font;
        graphics.fill(getX(), getY(), getRight(), getBottom(), 0xFF101820);
        if (world == null || world.terrain() == null) {
            graphics.drawCenteredString(font, Component.translatable("strato.preview.original"), getX() + width / 2, getY() + height / 2 - 4, 0xFFAAAAAA);
            return;
        }
        if (shown != null && shown.request().mode() == mode) {
            if (mode == PreviewMode.VIEW_3D) {
                renderMesh(graphics, shown);
            } else {
                renderPicture(graphics, mouseX, mouseY);
            }
        }
        graphics.renderOutline(getX(),getY(),width,height,isHoveredOrFocused()?0xfffce59f:0xff8e8067);
        double time=(net.minecraft.Util.getMillis()-impact)*.001;
        if (!LocalEffects.still() && time>=0 && time<.34) {
            int inset=1+(int)Math.round(4*Math.exp(-10*time)*Math.abs(Math.sin(28*time)));
            graphics.renderOutline(getX()+inset,getY()+inset,width-2*inset,height-2*inset,
                    (int)(210*(1-time/.34))<<24|0xffdb7a);
        }
        if (generator.isBusy()) {
            graphics.drawString(font, Component.translatable("strato.preview.working"), getX() + 4, getBottom() - 12, 0xFFFFFF55);
        } else if (stale) {
            graphics.drawString(font, Component.translatable("strato.preview.stale"), getX() + 4, getBottom() - 12, 0xFFFFAA55);
        } else if (generator.failure() != null) {
            graphics.drawString(font, Component.translatable("strato.preview.failed"), getX() + 4, getBottom() - 12, 0xFFFF5555);
        }
    }

    private void upload(PreviewImage image) {
        if (texture == null || texture.getPixels() == null || texture.getPixels().getWidth() != image.width() || texture.getPixels().getHeight() != image.height()) {
            if (texture != null) {
                Minecraft.getInstance().getTextureManager().release(TEXTURE_ID);
            }
            texture = new DynamicTexture(image.width(), image.height(), false);
            Minecraft.getInstance().getTextureManager().register(TEXTURE_ID, texture);
        }
        NativeImage pixels = texture.getPixels();
        for (int y = 0; y < image.height(); y++) {
            for (int x = 0; x < image.width(); x++) {
                int argb = image.pixels()[y * image.width() + x];
                int abgr = (argb & 0xFF00FF00) | ((argb >> 16) & 0xFF) | ((argb & 0xFF) << 16);
                pixels.setPixelRGBA(x, y, abgr);
            }
        }
        texture.upload();
    }

    /** The flat picture, fitted into the panel, with spawn, zones, scale and coordinates for the map. */
    private void renderPicture(GuiGraphics graphics, int mouseX, int mouseY) {
        if (texture == null || shown == null) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        int imageWidth = shown.width(), imageHeight = shown.height();
        double fitX = width / (double) imageWidth, fitY = height / (double) imageHeight;
        if (mode == PreviewMode.TOP) {
            fitX = fitY = Math.min(fitX, fitY);
        }
        int drawWidth = (int) (imageWidth * fitX), drawHeight = (int) (imageHeight * fitY);
        int left = getX() + (width - drawWidth) / 2, top = getY() + (height - drawHeight) / 2;
        graphics.blit(TEXTURE_ID, left, top, drawWidth, drawHeight, 0, 0, imageWidth, imageHeight, imageWidth, imageHeight);

        PreviewRequest request = shown.request();
        double pixelBlocks = request.blocksPerPixel() / fitX;
        boolean inside = mouseX >= left && mouseX < left + drawWidth && mouseY >= top && mouseY < top + drawHeight;
        if (mode == PreviewMode.TOP) {
            FrontierSettings settings = world.settings();
            int spawnX = left + (int) ((0 - request.centerX()) / pixelBlocks + drawWidth / 2.0);
            int spawnY = top + (int) ((0 - request.centerZ()) / pixelBlocks + drawHeight / 2.0);
            graphics.enableScissor(left, top, left + drawWidth, top + drawHeight);
            circle(graphics, spawnX, spawnY, settings.get(FrontierParams.START_RADIUS) / pixelBlocks, 0xFFFFD84A);
            circle(graphics, spawnX, spawnY, settings.get(FrontierParams.LARGE_ZONE) / pixelBlocks, 0xFF7FD0FF);
            graphics.fill(spawnX - 2, spawnY - 2, spawnX + 3, spawnY + 3, 0xFFFF3030);
            graphics.disableScissor();
            scaleBar(graphics, left + 4, top + drawHeight - 14, pixelBlocks);
            if (inside) {
                long x = Math.round(request.centerX() + (mouseX - left - drawWidth / 2.0) * pixelBlocks);
                long z = Math.round(request.centerZ() + (mouseY - top - drawHeight / 2.0) * pixelBlocks);
                coordinates(graphics, Component.translatable("strato.preview.coordinates.xz", x, z, Math.round(Math.sqrt(x * x + z * z))));
            }
        } else if (mode == PreviewMode.SIDE) {
            scaleBar(graphics, left + 4, top + drawHeight - 14, pixelBlocks);
            if (inside) {
                long x = Math.round(request.centerX() + (mouseX - left - drawWidth / 2.0) * pixelBlocks);
                long y = Math.round(shown.topY() - (mouseY - top) / fitY * 2);
                coordinates(graphics, Component.translatable("strato.preview.coordinates.xy", x, y));
            }
        } else if (mode == PreviewMode.SECTION) {
            if (drawWidth >= SECTION_LABEL_MIN_WIDTH) {
                graphics.drawString(font, Component.translatable("strato.preview.section.spawn"), left + 3, top + 3, 0xFF202020, false);
                graphics.drawString(font, Component.translatable("strato.preview.section.far", request.sectionDistance()), left + drawWidth / 2 + 3, top + 3, 0xFF202020, false);
            }
            if (inside) {
                long y = Math.round(shown.topY() - (mouseY - top) / fitY);
                coordinates(graphics, Component.translatable("strato.preview.coordinates.y", y));
            }
        }
    }

    private void coordinates(GuiGraphics graphics, Component text) {
        Font font = Minecraft.getInstance().font;
        int textWidth = font.width(text);
        graphics.fill(getRight() - textWidth - 6, getY() + 2, getRight() - 2, getY() + 13, 0xA0000000);
        graphics.drawString(font, text, getRight() - textWidth - 4, getY() + 4, 0xFFFFFFFF);
    }

    private void scaleBar(GuiGraphics graphics, int x, int y, double blocksPerScreenPixel) {
        int blocks = SCALE_STEPS[0];
        for (int step : SCALE_STEPS) {
            if (step / blocksPerScreenPixel <= width / 4.0) {
                blocks = step;
            }
        }
        int length = (int) Math.max(4, blocks / blocksPerScreenPixel);
        graphics.fill(x, y + 8, x + length, y + 10, 0xFFFFFFFF);
        graphics.fill(x, y + 5, x + 1, y + 10, 0xFFFFFFFF);
        graphics.fill(x + length - 1, y + 5, x + length, y + 10, 0xFFFFFFFF);
        graphics.drawString(Minecraft.getInstance().font, Component.translatable("strato.unit.blocks", blocks), x + length + 3, y + 3, 0xFFFFFFFF);
    }

    private static void circle(GuiGraphics graphics, int cx, int cy, double radius, int color) {
        if (radius < 2 || radius > 4000) {
            return;
        }
        int points = (int) Mth.clamp(radius * 2, 24, 720);
        for (int i = 0; i < points; i++) {
            double angle = 2 * Math.PI * i / points;
            int x = cx + (int) Math.round(Math.cos(angle) * radius);
            int y = cy + (int) Math.round(Math.sin(angle) * radius);
            graphics.fill(x, y, x + 1, y + 1, color);
        }
    }

    /** The height field as lit boxes, turned by the mouse. */
    private void renderMesh(GuiGraphics graphics, PreviewImage field) {
        coast();
        int size = field.width();
        float cellBlocks = (float) field.request().blocksPerPixel();
        float scale = Math.min(width, height) / (float) size * 1.05f;
        float heightScale = 1 / cellBlocks;

        graphics.enableScissor(getX(), getY(), getRight(), getBottom());
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.enableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(getX() + width / 2f, getY() + height / 2f, 300);
        pose.scale(scale, scale, scale);
        pose.mulPose(Axis.XP.rotationDegrees(-pitch));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        Matrix4f matrix = pose.last().pose();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float half = size / 2f;
        boolean any = false;
        for (int layer = 0; layer < 2; layer++) {
            float[] tops = layer == 0 ? field.tops() : field.lowerTops();
            float[] bottoms = layer == 0 ? field.bottoms() : field.lowerBottoms();
            for (int j = 0; j < size; j++) {
                for (int i = 0; i < size; i++) {
                    int index = j * size + i;
                    float top = tops[index];
                    if (Float.isNaN(top)) continue;
                    any = true;
                    float x0 = i - half, x1 = x0 + 1, z0 = j - half, z1 = z0 + 1;
                    float yTop = -(top - 80) * heightScale;
                    float yBottom = -(bottoms[index] - 80) * heightScale;
                    int color = layer == 0 ? field.pixels()[index] : 0xFF777780;
                    quad(buffer, matrix, x0, yTop, z0, x1, yTop, z0, x1, yTop, z1, x0, yTop, z1, color, 1.0f);
                    quad(buffer, matrix, x0, yBottom, z0, x1, yBottom, z0, x1, yBottom, z1, x0, yBottom, z1, 0xFF5A5A60, 0.55f);
                    side(buffer, matrix, tops, size, i + 1, j, yTop, yBottom, heightScale, x1, z0, x1, z1, 0.8f);
                    side(buffer, matrix, tops, size, i - 1, j, yTop, yBottom, heightScale, x0, z0, x0, z1, 0.7f);
                    side(buffer, matrix, tops, size, i, j + 1, yTop, yBottom, heightScale, x0, z1, x1, z1, 0.75f);
                    side(buffer, matrix, tops, size, i, j - 1, yTop, yBottom, heightScale, x0, z0, x1, z0, 0.65f);
                }
            }
        }
        if (any) {
            BufferUploader.drawWithShader(buffer.buildOrThrow());
        }
        pose.popPose();
        RenderSystem.enableCull();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        graphics.disableScissor();
        if (width >= SECTION_LABEL_MIN_WIDTH) {
            Component hint = Component.translatable("strato.preview.3d.hint");
            graphics.drawString(Minecraft.getInstance().font, hint, getX() + 4, getBottom() - 24, 0xFFCCCCCC);
        }
        coordinates(graphics, Component.translatable("strato.preview.coordinates.xz", Math.round(centerX), Math.round(centerZ),
                Math.round(Math.sqrt(centerX * centerX + centerZ * centerZ))));
    }

    /** A stone wall on one side of a column, down to the neighbour or, at an island edge, to the column bottom. */
    private static void side(BufferBuilder buffer, Matrix4f matrix, float[] tops, int size, int ni, int nj, float yTop, float yBottom,
                             float heightScale, float ax, float az, float bx, float bz, float light) {
        float neighbour = ni >= 0 && nj >= 0 && ni < size && nj < size ? tops[nj * size + ni] : Float.NaN;
        float lower = Float.isNaN(neighbour) ? yBottom : Math.min(yBottom, -(neighbour - 80) * heightScale);
        if (lower <= yTop) return;
        quad(buffer, matrix, ax, yTop, az, bx, yTop, bz, bx, lower, bz, ax, lower, az, 0xFF808084, light);
    }

    private static void quad(BufferBuilder buffer, Matrix4f matrix, float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3, int argb, float light) {
        int r = (int) (((argb >> 16) & 0xFF) * light), g = (int) (((argb >> 8) & 0xFF) * light), b = (int) ((argb & 0xFF) * light);
        buffer.addVertex(matrix, x0, y0, z0).setColor(r, g, b, 255);
        buffer.addVertex(matrix, x1, y1, z1).setColor(r, g, b, 255);
        buffer.addVertex(matrix, x2, y2, z2).setColor(r, g, b, 255);
        buffer.addVertex(matrix, x3, y3, z3).setColor(r, g, b, 255);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (!isMouseOver(mouseX, mouseY) && !isFocused()) {
            return false;
        }
        if (mode == PreviewMode.VIEW_3D && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            long now=net.minecraft.Util.getMillis();
            double dt=Math.clamp(now-turnTime,8L,64L)*.001;
            turnTime=now;
            spinX=Mth.clamp(.65*spinX+.35*dragX/dt,-150,150);
            spinY=Mth.clamp(.65*spinY+.35*dragY/dt,-110,110);
            MenuFeedback.play(MenuFeedback.Cue.DRAG,0);
            yaw += (float) dragX;
            pitch = Mth.clamp(pitch + (float) dragY, -89, 89);
            return true;
        }
        if (mode == PreviewMode.SECTION) {
            return false;
        }
        double screenBlocks = shown == null ? blocksPerPixel : shown.request().blocksPerPixel() * shown.width() / (double) Math.min(width, height);
        double cos = Math.cos(Math.toRadians(yaw)), sin = Math.sin(Math.toRadians(yaw));
        double dx = mode == PreviewMode.VIEW_3D ? dragX * cos + dragY * sin : dragX;
        double dz = mode == PreviewMode.VIEW_3D ? dragY * cos - dragX * sin : dragY;
        MenuFeedback.play(MenuFeedback.Cue.DRAG,0);
        centerX -= dx * screenBlocks;
        if (mode != PreviewMode.SIDE) {
            centerZ -= dz * screenBlocks;
        }
        refresh();
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (isMouseOver(mouseX, mouseY)) {
            feedback(MenuFeedback.Cue.DOWN,1);
            spinX=spinY=0;
            turnTime=net.minecraft.Util.getMillis();
            setFocused(true);
            return true;
        }
        return false;
    }

    @Override public void onRelease(double x,double y) {
        feedback(MenuFeedback.Cue.UP,1);
        super.onRelease(x,y);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!isMouseOver(mouseX, mouseY) || mode == PreviewMode.SECTION) {
            return false;
        }
        feedback(MenuFeedback.Cue.SCROLL,scrollY>0?1:0);
        blocksPerPixel = Mth.clamp(blocksPerPixel * Math.pow(0.8, scrollY), MIN_ZOOM, MAX_ZOOM);
        refresh();
        return true;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
