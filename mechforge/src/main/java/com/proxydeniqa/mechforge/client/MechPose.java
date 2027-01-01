package com.proxydeniqa.mechforge.client;

import com.proxydeniqa.mechforge.Build;
import com.proxydeniqa.mechforge.Limbs;

/** Поза робота в один момент. Не зависит от Minecraft. Углы в градусах, если не сказано иначе. */
public final class MechPose {
    public float time;
    /** Фаза шага 0..1, размах 0..1, бег 0..1 и куда идёт относительно корпуса (вправо, вперёд). */
    public float step;
    public float stride;
    public float run;
    public float side;
    public float ahead = 1;
    /** Поворот торса относительно ног, плюс = вправо. twistHit - добавка от удара. */
    public float twist;
    public float twistHit;
    /** Наклон торса вперёд и крен вправо. */
    public float lean;
    public float bank;
    /** Корпус просел на ногах 0..1 и в воздухе 0..1. */
    public float squash;
    public float air;
    /** Голова относительно торса: вправо и вниз. */
    public float headYaw;
    public float headPitch;
    /** Пасть дракона, забрало рыцаря, зрачок циклопа: 0..1. */
    public float jaw;
    /** Куда целится пилот, плюс = вниз. */
    public float aim;
    /** Руки: [правая, левая] вперёд, в сторону, сгиб локтя. */
    public final float[] raise = {8, 8};
    public final float[] out = {12, 12};
    public final float[] bend = {34, 34};
    /** Поршень кулака 0..1 и сжатие пальцев 0..1. */
    public final float[] piston = {0, 0};
    public float grip = 0.75F;
    /** Поворот бура и его раскрутка 0..1. */
    public float spin;
    public float whirl;
    /** Питание 0..1: 0 = спит, неон погас, голова опущена. */
    public float power = 1;
    /** Сломан 0..1: осел и повис. */
    public float slump;
    /** Посадка. */
    public float hatch;
    public float slide;
    public float drop;
    /** Летит 0..1 и наклон всего робота носом вниз. */
    public float fly;
    public float tilt;
    /** Крылья: раскрыты 0..1, взмах (плюс = вверх), кончики отведены назад, сопла ранца 0 = вниз, 1 = назад. */
    public float spread;
    public float flap;
    public float sweep;
    public float vector;
    /** Поворот винта, градусы. */
    public float rotor;
    /** Хвост: наклон основания, общий изгиб (минус = вверх), увод влево у основания, середины и кончика. Звенья выдвинуты, клещи раскрыты и горелка горит: 0..1. */
    public float tailRise = -12;
    public float tailCurl = -122;
    public final float[] tail = {0, 0, 0};
    public float claw;
    public float nip = 0.35F;
    public float torch;
    /** Крюк: 0 - кошка на месте, 1 - улетела с правой руки, 2 - с левой. Поворот барабана и доля выпущенной цепи. */
    public int hooked;
    public float winch;
    public float paid;
    /** Вентилятор мотора, градусы, и нагрузка на мотор 0..1. */
    public float fan;
    public float effort = 0.15F;
    /** Сборка в ангаре: 0 = пусто, 1 = готов. */
    public float built = 1;
    /** Заряд ультимейта 0..1: от него ярче ядро. */
    public float charge;
    /** Упоры осады выдвинуты и ракетные шахты подняты: 0..1. */
    public float siege;
    public float pods;
    /** 1 = правый кулак улетел на цепи. */
    public float fired;
    /** Голова копит заряд 0..1: громоотвод рыцаря, кольца циклопа, перья ворона. */
    public float gather;
    /** Катушки пушек раскалились 0..1: [правая, левая]. */
    public final float[] hot = {0, 0};
    /** Клешни разогнались 0..1: лезвия светятся. */
    public float heat;
    /** Оторванные детали, по биту на номер из Limbs. sunk 1 = без ног, лежит на земле. */
    public int gone;
    /** Чужие детали по номерам Limbs: сборка робота, с которого сняты. null = своя. */
    public Build[] grafts = new Build[Limbs.COUNT];
    public float sunk;
    /** Сундук на спине: крышка открыта 0..1, внутри что-то есть. */
    public float lid;
    public boolean full;
    /** Дракон перегревается от луча 0..1: краснеют жабры, горло белеет. */
    public float burn;
    /** Земля под каждой ногой: насколько выше или ниже опоры робота, пиксели модели. */
    public final float[] lift = {0, 0};
    /** Корпус опустился или поднялся за ногами. */
    public float sag;
    /** Наплечники подпрыгивают от удара. */
    public float jolt;
    /** Иней на верхних гранях 0..1. */
    public float frost;
    /** Подводный набор: 1 = стоит. Поворот винтов, градусы, и заряжен ли гарпун 0..1. */
    public float marine;
    public float screw;
    public float spear = 1;
    /** Музыка в кабине: 1 = играет. */
    public float music;
    /** Магниты держат блоки 0..1: полюса светятся. */
    public float pull;
    /** Титан во второй и третьей фазе: броня лопнула, внутри жар. 0, 0.5, 1. */
    public float fury;
    /** Насколько далеко камера: см. Rig.far. */
    public int far;
    /** Вспышка брони после прокачки 0..1. */
    public float flash;
}
