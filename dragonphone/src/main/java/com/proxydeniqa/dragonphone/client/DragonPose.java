package com.proxydeniqa.dragonphone.client;

/**
 * Поза дракона в один момент времени. Не зависит от Minecraft.
 *
 * @param time  возраст в тиках
 * @param air   0 = стоит на земле, 1 = летит
 * @param flap  положение во взмахе 0..1, 0 = крылья вверху
 * @param power сила взмаха: на подъёме большая, в планировании маленькая
 * @param yaw   поворот головы относительно тела, градусы
 * @param pitch наклон головы, плюс = вниз
 * @param jaw   насколько открыта пасть 0..1
 * @param bank  крен в повороте, градусы
 * @param climb  наклон корпуса, плюс = носом вверх, градусы
 * @param step   фаза шага, радианы
 * @param stride размах шага 0..1
 * @param charge боевая стойка: броня раскрыта, крылья расправлены 0..1
 * @param beam   луч бьёт, мощность 0..1
 * @param coil   шея: плюс = сжата назад, как пружина, минус = выброшена вперёд
 * @param squash корпус просел, пружинит на лапах
 * @param dive  пикирование 0..1: крылья прижаты
 * @param rest   0 = на ногах, 1 = лежит на брюхе
 * @param doze   сон 0..1: голова и хвост свёрнуты, неон еле дышит
 * @param spread крылья раскрыты на земле 0..1
 * @param paw    правая передняя лапа роет землю: плюс = поднята и вынесена вперёд
 * @param blink  глаза закрыты 0..1
 * @param hatch  люк в брюхе открыт 0..1
 * @param drop   кресло спущено на землю 0..1
 * @param kick   лапы в полёте: плюс = назад, градусы
 * @param twitch дрожь пальцев крыла, около -1..1
 * @param lash   хвост поднят, градусы
 */
public record DragonPose(float time, float air, float flap, float power, float yaw, float pitch, float jaw, float bank, float dive, float climb, float step, float stride,
        float charge, float beam, float coil, float squash, float rest, float doze, float spread, float paw, float blink, float hatch, float drop,
        float kick, float twitch, float lash) {}
