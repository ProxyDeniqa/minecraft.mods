package com.proxydeniqa.mechforge.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.proxydeniqa.mechforge.Build;
import com.proxydeniqa.mechforge.BuildCode;
import com.proxydeniqa.mechforge.MechNetwork;
import com.proxydeniqa.mechforge.MechTuning;
import com.proxydeniqa.mechforge.Purse;
import com.proxydeniqa.mechforge.Skill;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Меню ангара: детали слева, робот посередине, характеристики справа, краски снизу. */
public class HangarScreen extends Screen {
    private final MechNetwork.Open open;
    private final MechMotion motion = new MechMotion();
    private ForgeLayout layout;
    private EditBox name;
    private Build build;
    private String typed;
    private float turn = 28;
    private float tilt = 8;
    private float zoom = 1;
    private int still;
    private int ticks;
    /** Сколько тиков ещё показывать крылья раскрытыми. */
    private int shown;
    /** Ждём ответ сервера на «+»: пока он не пришёл, второй раз не платим. */
    private int waiting;
    /** Код, набранный в поле имени: применяем в следующем тике. */
    private String entered;
    private int noted;
    /** Приём, который робот показывает после выбора детали: какой и сколько тиков уже. */
    private Skill demo;
    private int demoAge;
    private float lift;
    private float liftWas;
    private float gone;
    private float goneWas;

    public HangarScreen(MechNetwork.Open open) {
        super(Component.translatable("menu.mechforge.title"));
        this.open = open;
        this.build = open.build();
        this.typed = open.name();
    }

    @Override
    protected void init() {
        layout = new ForgeLayout(width, height, open.build().leveled(build.levels()));
        layout.build = build;
        layout.owned = open.owned();
        layout.trophies = open.trophies();
        purse();
        int[] box = layout.nameBox();
        name = new EditBox(font, box[0], box[1], box[2], 16, Component.translatable("menu.mechforge.name"));
        name.setMaxLength(MechTuning.NAME_LENGTH);
        name.setHint(Component.translatable("menu.mechforge.name"));
        name.setValue(typed);
        name.setResponder(text -> {
            if (BuildCode.begins(text)) { // код диктуют голосом и набирают прямо здесь, имя робота ждёт
                if (BuildCode.read(text).state() != BuildCode.NONE) {
                    entered = text;
                }
            } else {
                typed = text;
            }
        });
        addRenderableWidget(name);
    }

    private void purse() {
        if (minecraft.player != null) {
            layout.have = Purse.count(minecraft.player);
            layout.free = minecraft.player.isCreative();
        }
    }

    /** Сервер поднял уровень: броня вспыхивает. */
    void levels(int levels) {
        waiting = 0;
        layout.levels(levels);
        build = layout.build;
        motion.flash = MechMotion.FLASH;
    }

    @Override
    public void tick() {
        ticks++;
        waiting = Math.max(0, waiting - 1);
        purse();
        if (entered != null) {
            String code = entered;
            entered = null;
            name.setValue(typed);
            paste(code);
        }
        if (noted > 0 && --noted == 0) {
            layout.note = "";
        }
        if (still > 0) {
            still--;
        } else {
            turn += 0.7F;
        }
        motion.build = build;
        shown = Math.max(0, shown - 1);
        motion.display = shown > 0 && build.flies();
        motion.lid = shown > 0;
        motion.full = true;
        motion.hands = new Build.Arms[] {build.armsPart(), Build.Arms.values()[build.leftArm()]};
        show();
        motion.tick();
    }

    /** Выбрали руки, ноги, торс или ядро: робот тут же показывает приём. */
    private void demo(int key) {
        demo = Skill.of(build, key);
        demoAge = 0;
        still = Math.max(still, 70); // не крутится, пока показывает
    }

    private void show() {
        liftWas = lift;
        goneWas = gone;
        int last = demo == null ? 0 : switch (demo) {
            case SIEGE, PHANTOM -> 50;
            case LEAP -> 40;
            case GRAPPLE -> 26;
            default -> demo.busy;
        };
        if (demo != null && ++demoAge > last) {
            demo = null;
        }
        motion.hookArm = demo == Skill.GRAPPLE && demoAge < 18 ? 0 : -1; // выстрелит вверх и смотает
        motion.hookPitch = 38;
        motion.hookFar = 2;
        boolean busy = demo != null && demoAge <= demo.busy;
        motion.skill = busy ? demo : null;
        motion.skillAge = busy ? demoAge : -1;
        motion.siege = demo == Skill.SIEGE;
        motion.fired = demo == Skill.HARPOON && demoAge >= 6 && demoAge < 26 ? 2 : 0;
        // Прыжок в меню невысокий: робот не должен вылететь за рамку.
        float up = demo == Skill.LEAP ? (demoAge - 5) / 24F : demo == Skill.POUNCE ? (demoAge - 3) / 12F : -1;
        lift = up > 0 && up < 1 ? (demo == Skill.LEAP ? 15 : 6) * 4 * up * (1 - up) : 0;
        motion.air = lift > 0.5F;
        motion.rise = (lift - liftWas) * 0.1;
        gone = Math.max(0, Math.min(1, gone + (demo == Skill.PHANTOM && demoAge < 40 ? 0.12F : -0.12F)));
    }

    private void note(String text, String hint, boolean wrong) {
        layout.note = text;
        layout.hint = Component.translatable(hint).getString();
        layout.wrong = wrong;
        noted = 160;
    }

    /** Чужая сборка: детали и краски из кода, уровни свои. */
    private void paste(String text) {
        BuildCode.Found found = BuildCode.read(text);
        if (found.state() != BuildCode.GOOD) {
            boolean newer = found.state() == BuildCode.NEWER;
            note(Component.translatable(newer ? "menu.mechforge.code_newer" : "menu.mechforge.code_none").getString(), newer ? "menu.mechforge.code_newer2" : "menu.mechforge.code_none2", true);
            return;
        }
        build = found.build().leveled(build.levels()).crowned(open.trophies());
        layout.build = build;
        shown = build.flies() ? 90 : 0;
        motion.flash = MechMotion.FLASH;
        note(BuildCode.of(build), "menu.mechforge.code_pasted", false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Своя подложка вместо размытого мира. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        ForgeLayout.Paint paint = paint(graphics);
        layout.hover(mouseX, mouseY);
        layout.below(paint);
        robot(graphics, partialTick);
        // Надписи выше модели: иначе голова робота закрыла бы строку состояния.
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 800);
        layout.above(paint, mouseX, mouseY, status());
        graphics.pose().popPose();
    }

    private String status() {
        return switch (open.state()) {
            case MechNetwork.Open.HERE -> Component.translatable("menu.mechforge.here").getString();
            case MechNetwork.Open.AWAY -> Component.translatable("menu.mechforge.away", open.mech().getX(), open.mech().getY(), open.mech().getZ()).getString();
            default -> Component.translatable("menu.mechforge.none").getString();
        };
    }

    private ForgeLayout.Paint paint(GuiGraphics graphics) {
        return new ForgeLayout.Paint() {
            @Override
            public void fill(int x0, int y0, int x1, int y1, int color) {
                graphics.fill(x0, y0, x1, y1, color);
            }

            @Override
            public void text(String text, int x, int y, int color) {
                graphics.drawString(font, text, x, y, color, false);
            }

            @Override
            public void item(int kind, int x, int y, String count) {
                ItemStack stack = new ItemStack(Purse.item(kind));
                graphics.renderFakeItem(stack, x, y);
                graphics.renderItemDecorations(font, stack, x, y, count);
            }

            @Override
            public int width(String text) {
                return font.width(text);
            }

            @Override
            public String word(String key) {
                return Component.translatable(key).getString();
            }
        };
    }

    private void robot(GuiGraphics graphics, float partialTick) {
        graphics.flush();
        graphics.enableScissor(layout.left + 1, layout.top + 1, layout.right - 1, layout.bottom - 1);
        PoseStack stack = graphics.pose();
        stack.pushPose();
        float high = layout.bottom - layout.top;
        // С раскрытыми крыльями и хвостом робот шире: отъезжаем.
        MechPose pose = motion.pose(ticks + partialTick, partialTick);
        float scale = Math.min(high / (build.flies() ? 80 : 72), (layout.right - layout.left) / (52 + (build.tailed() ? 14 : 0) + 46 * pose.spread)) * zoom;
        // Робот стоит на сетке пола; z с запасом, чтобы модель не ушла за фон.
        stack.translate((layout.left + layout.right) / 2F, layout.bottom - 12 + (zoom - 1) * high * 0.42F - (liftWas + (lift - liftWas) * partialTick) * scale, 400);
        stack.scale(scale, -scale, scale);
        stack.mulPose(Axis.XP.rotationDegrees(tilt));
        stack.mulPose(Axis.YP.rotationDegrees(180 + turn + (still > 0 ? 0 : 0.7F * partialTick)));
        Lighting.setupForEntityInInventory();
        VertexConsumer buffer = graphics.bufferSource().getBuffer(RenderType.entityCutoutNoCull(MechRenderer.TEXTURE));
        MechGeometry.build(layout.shown(), pose, MechRenderer.sink(buffer, stack.last(), MechGeometry.palette(build, null), LightTexture.FULL_BRIGHT, false, goneWas + (gone - goneWas) * partialTick));
        graphics.flush();
        Lighting.setupFor3DItems();
        stack.popPose();
        graphics.disableScissor();
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (super.mouseClicked(x, y, button)) {
            return true;
        }
        setFocused(null);
        if (button == 1 && layout.left(x, y)) {
            build = layout.build;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
            return true;
        }
        if (button != 0) {
            return false;
        }
        int what = layout.click(x, y);
        if (what == ForgeLayout.NOTHING) {
            return layout.inView(x, y);
        }
        if (what == ForgeLayout.RAISE) {
            if (waiting == 0) {
                waiting = 40;
                PacketDistributor.sendToServer(new MechNetwork.Raise(open.hangar(), layout.raised, build.slot(layout.raised)));
            }
            return true;
        }
        if (what == ForgeLayout.COPY || what == ForgeLayout.PASTE) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
            if (what == ForgeLayout.COPY) {
                minecraft.keyboardHandler.setClipboard(BuildCode.of(build));
                note(BuildCode.of(build), "menu.mechforge.code_copied", false);
            } else {
                paste(minecraft.keyboardHandler.getClipboard());
            }
            return true;
        }
        // Выбрал полёт - раскроет, выбрал хвост - клюнет.
        if (layout.build.back() != build.back()) {
            shown = 90;
            motion.tailHit += layout.build.tailed() ? 1 : 0;
        }
        Build was = build;
        build = layout.build;
        for (int key = 0; key < Skill.KEYS; key++) {
            if (what == ForgeLayout.CHANGED && build.slot(Skill.slot(key)) != was.slot(Skill.slot(key))) {
                demo(key);
            }
        }
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        if (what == ForgeLayout.BUILD) {
            PacketDistributor.sendToServer(new MechNetwork.Assemble(open.hangar(), build, typed));
            onClose();
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (layout.inView(x, y)) {
            still = 60;
            turn += (float) dx * 0.9F;
            tilt = Math.max(-20, Math.min(60, tilt + (float) dy * 0.5F));
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sideways, double by) {
        if (layout.inView(x, y)) {
            zoom = Math.max(0.7F, Math.min(2.4F, zoom + (float) by * 0.12F));
            return true;
        }
        return super.mouseScrolled(x, y, sideways, by);
    }
}
